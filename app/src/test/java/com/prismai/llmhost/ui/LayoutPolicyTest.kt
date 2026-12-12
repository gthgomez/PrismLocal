package com.prismai.llmhost.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.dp
import com.prismai.llmhost.ui.chat.ScrollFollowPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutPolicyTest {

    @Test
    fun shortHeight_collapsesTheTray() {
        assertFalse(LayoutPolicy.trayVisible(attachmentCount = 4, isShortHeight = true))
    }

    @Test
    fun normalHeight_keepsTheTray() {
        assertTrue(LayoutPolicy.trayVisible(attachmentCount = 4, isShortHeight = false))
    }

    @Test
    fun noAttachments_neverShowsATray() {
        assertFalse(LayoutPolicy.trayVisible(attachmentCount = 0, isShortHeight = false))
    }

    @Test
    fun shortHeight_compactsTheHeader() {
        assertTrue(LayoutPolicy.headerCompact(availableHeightDp = 380.dp))
        assertFalse(LayoutPolicy.headerCompact(availableHeightDp = 800.dp))
    }

    @Test
    fun followPolicy_followsUntilTheUserScrollsAway() {
        val p = ScrollFollowPolicy()
        assertTrue(p.shouldAutoScroll())
        p.onUserScrolledAway()
        assertFalse("must not yank the reader back", p.shouldAutoScroll())
    }

    @Test
    fun followPolicy_resumesWhenTheUserReturnsToTheBottom() {
        val p = ScrollFollowPolicy()
        p.onUserScrolledAway()
        p.onUserScrolledToBottom()
        assertTrue(p.shouldAutoScroll())
    }

    @Test
    fun finishedReply_canGrowAfterScrollingWithoutDetaching() {
        val p = ScrollFollowPolicy()
        p.onLayout(atBottom = true, pastTop = true)
        p.onPostScroll(Offset(0f, 8f), Offset.Zero, NestedScrollSource.SideEffect)
        p.onLayout(atBottom = false, pastTop = true)
        assertTrue(p.shouldAutoScroll())
        p.onLayout(atBottom = true, pastTop = false)
        assertTrue("keep the space gained by collapsing the header", p.headerCollapsed)
    }

    @Test
    fun dragToHistory_staysDetachedThroughCompletionUntilBackAtBottom() {
        val p = ScrollFollowPolicy()
        p.onLayout(atBottom = true, pastTop = true)
        p.onPostScroll(Offset(0f, 24f), Offset.Zero, NestedScrollSource.UserInput)
        p.onLayout(atBottom = false, pastTop = false)
        assertFalse(p.headerCollapsed)
        assertFalse(p.shouldAutoScroll())
        p.onPostScroll(Offset(0f, -8f), Offset.Zero, NestedScrollSource.UserInput)
        p.onLayout(atBottom = false, pastTop = true)
        assertFalse(p.shouldAutoScroll())
        p.onLayout(atBottom = true, pastTop = true)
        assertTrue(p.shouldAutoScroll())
    }

    @Test
    fun unconsumedDrag_doesNotDetachAShortConversation() {
        val p = ScrollFollowPolicy()
        p.onPostScroll(Offset.Zero, Offset(0f, 24f), NestedScrollSource.UserInput)
        p.onLayout(atBottom = false, pastTop = false)
        assertTrue(p.shouldAutoScroll())
    }

    @Test
    fun jumpButton_onlyAppearsWhenBrowsingEarlierMessages() {
        val p = ScrollFollowPolicy()
        assertFalse(p.showJumpToBottom(hasMessages = true, canScrollForward = true))
        p.onPostScroll(Offset(0f, 24f), Offset.Zero, NestedScrollSource.UserInput)
        assertFalse("onboarding has no replies", p.showJumpToBottom(hasMessages = false, canScrollForward = true))
        assertTrue(p.showJumpToBottom(hasMessages = true, canScrollForward = true))
        assertFalse(p.showJumpToBottom(hasMessages = true, canScrollForward = false))
    }
}
