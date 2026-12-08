package space.bitos.app.ui

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ShellOverlayStackTest {

    @Test
    fun pushPopFollowsLifoOrderAndDeduplicatesConsecutiveEntries() {
        val stack = ShellOverlayStack()
        assertTrue(stack.isEmpty)
        assertNull(stack.current)

        stack.push(ShellOverlay.More)
        stack.push(ShellOverlay.More) // duplicate consecutive push ignored
        assertEquals(1, stack.size)

        stack.push(ShellOverlay.Settings("lightning"))
        stack.push(ShellOverlay.StaticPage("privacy"))
        assertEquals(3, stack.size)
        assertEquals(ShellOverlay.StaticPage("privacy"), stack.current)

        assertEquals(ShellOverlay.StaticPage("privacy"), stack.pop())
        assertEquals(ShellOverlay.Settings("lightning"), stack.current)
        assertEquals(ShellOverlay.Settings("lightning"), stack.pop())
        assertEquals(ShellOverlay.More, stack.current)
        assertEquals(ShellOverlay.More, stack.pop())
        assertTrue(stack.isEmpty)
        assertNull(stack.pop())
    }

    @Test
    fun replaceTopSwapsSiblingOverlayAndClearResetsStack() {
        val stack = ShellOverlayStack()
        stack.push(ShellOverlay.CreateHub)
        assertTrue(stack.hidesBottomBar)

        stack.replaceTop(ShellOverlay.TrendingSounds)
        assertEquals(1, stack.size)
        assertEquals(ShellOverlay.TrendingSounds, stack.current)
        assertTrue(stack.hidesBottomBar)

        stack.replaceTop(ShellOverlay.More)
        assertTrue(stack.hidesBottomBar)

        stack.replaceTop(ShellOverlay.AuthorProfile("aa".repeat(32)))
        assertFalse(stack.hidesBottomBar)

        stack.push(ShellOverlay.CreateNote())
        assertTrue(stack.hidesBottomBar)
        stack.clear()
        assertTrue(stack.isEmpty)
        assertFalse(stack.hidesBottomBar)
    }

    @Test
    fun containsAuthorProfileDetectsBuriedProfilesAcrossStack() {
        val stack = ShellOverlayStack()
        assertFalse(stack.containsAuthorProfile())

        stack.push(ShellOverlay.More)
        assertFalse(stack.containsAuthorProfile())

        stack.push(ShellOverlay.AuthorProfile("abcd"))
        assertTrue(stack.containsAuthorProfile())

        stack.push(ShellOverlay.AuthorBitz("abcd", "note1"))
        assertTrue(stack.containsAuthorProfile())

        stack.clear()
        assertFalse(stack.containsAuthorProfile())
    }
}
