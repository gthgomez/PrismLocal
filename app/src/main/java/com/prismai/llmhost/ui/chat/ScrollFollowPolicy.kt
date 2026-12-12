package com.prismai.llmhost.ui.chat

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource

@Composable
internal fun rememberTranscriptScroll(
    listState: LazyListState,
    chatId: String?,
    messageCount: Int,
): ScrollFollowPolicy {
    val policy = remember(chatId, messageCount == 0) { ScrollFollowPolicy() }
    LaunchedEffect(listState, policy, messageCount) {
        if (messageCount == 0) return@LaunchedEffect
        // The final bubble and the space above the composer can both change
        // after the last token. Follow the measured list through those changes.
        snapshotFlow { listState.layoutInfo to listState.isScrollInProgress }.collect { (layout, scrolling) ->
            // Each message has one row, followed by the bottom spacer.
            if (layout.totalItemsCount != messageCount + 1 || layout.viewportSize.height == 0) return@collect
            policy.onLayout(
                atBottom = !listState.canScrollForward,
                pastTop = listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 16,
            )
            if (!scrolling && policy.shouldAutoScroll() && listState.canScrollForward) {
                listState.requestScrollToItem(messageCount)
            }
        }
    }
    return policy
}

/**
 * Whether the transcript may auto-scroll.
 *
 * Requirement: keep the latest message visible when following the
 * conversation, but never pull someone away from older messages they are
 * reading. Auto-scroll resumes only when they return to the bottom.
 */
class ScrollFollowPolicy : NestedScrollConnection {
    private var following by mutableStateOf(true)
    var headerCollapsed by mutableStateOf(false)
        private set

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        // In this top-to-bottom list a downward drag moves toward older messages.
        if (source == NestedScrollSource.UserInput && consumed.y > 0f) onUserScrolledAway()
        return Offset.Zero
    }

    internal fun onLayout(atBottom: Boolean, pastTop: Boolean) {
        if (atBottom) onUserScrolledToBottom()
        // Collapsing the header can make the entire transcript fit again.
        // Expanding immediately would hide the reply and repeat that cycle.
        if (pastTop || !following) headerCollapsed = pastTop
    }

    fun onUserScrolledAway() {
        following = false
    }

    fun onUserScrolledToBottom() {
        following = true
    }

    fun shouldAutoScroll(): Boolean = following

    internal fun showJumpToBottom(hasMessages: Boolean, canScrollForward: Boolean): Boolean =
        hasMessages && !following && canScrollForward
}
