package space.bitos.app.ui.components

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class RichContentCacheTest {

    @AfterTest
    fun tearDown() {
        Nip27TokenCache.clear()
        MediaAspectRatioCache.clear()
    }

    @Test
    fun nip27TokenCacheReusesSameTokenListForRepeatedReads() {
        val first = Nip27TokenCache.tokenize("note-1", "Hello #bitcoin https://example.com")
        val second = Nip27TokenCache.tokenize("note-1", "Hello #bitcoin https://example.com")
        assertSame(first, second)
    }

    @Test
    fun mediaAspectRatioCacheStoresAndEvictsAtBound() {
        MediaAspectRatioCache.put("https://cdn.example/a.jpg", 1.5f)
        assertEquals(1.5f, MediaAspectRatioCache.get("https://cdn.example/a.jpg"))

        for (i in 0 until 600) {
            MediaAspectRatioCache.put("https://cdn.example/$i.jpg", 1.25f)
        }
        assertNull(MediaAspectRatioCache.get("https://cdn.example/a.jpg"))
        assertEquals(1.25f, MediaAspectRatioCache.get("https://cdn.example/599.jpg"))
    }
}
