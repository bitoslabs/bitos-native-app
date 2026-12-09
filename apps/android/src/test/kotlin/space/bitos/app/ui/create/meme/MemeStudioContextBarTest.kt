package space.bitos.app.ui.create.meme

import space.bitos.core.studio.MemeMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MemeStudioContextBarTest {

    @Test
    fun `center snap locks x and y to 0_5 within threshold`() {
        val nearBoth = computeCenterSnap(x = 0.51f, y = 0.485f, threshold = 0.025f)
        assertEquals(0.5f, nearBoth.x)
        assertEquals(0.5f, nearBoth.y)
        assertTrue(nearBoth.snapX)
        assertTrue(nearBoth.snapY)

        val nearXOnly = computeCenterSnap(x = 0.49f, y = 0.2f, threshold = 0.025f)
        assertEquals(0.5f, nearXOnly.x)
        assertEquals(0.2f, nearXOnly.y)
        assertTrue(nearXOnly.snapX)
        assertFalse(nearXOnly.snapY)

        val outside = computeCenterSnap(x = 0.3f, y = 0.7f, threshold = 0.025f)
        assertEquals(0.3f, outside.x)
        assertEquals(0.7f, outside.y)
        assertFalse(outside.snapX)
        assertFalse(outside.snapY)
    }

    @Test
    fun `unified dock categories adapt cleanly by mode`() {
        assertEquals(
            listOf(
                MemeStudioCategory.MEDIA,
                MemeStudioCategory.TEXT,
                MemeStudioCategory.STICKERS,
                MemeStudioCategory.AUDIO,
                MemeStudioCategory.STYLE,
                MemeStudioCategory.TIMELINE,
            ),
            MemeStudioCategory.visibleFor(MemeMode.VIDEO),
        )
        assertEquals(
            listOf(
                MemeStudioCategory.MEDIA,
                MemeStudioCategory.TEXT,
                MemeStudioCategory.STICKERS,
                MemeStudioCategory.STYLE,
                MemeStudioCategory.TIMELINE,
            ),
            MemeStudioCategory.visibleFor(MemeMode.GIF),
        )
        assertEquals(
            listOf(
                MemeStudioCategory.MEDIA,
                MemeStudioCategory.TEXT,
                MemeStudioCategory.STICKERS,
                MemeStudioCategory.STYLE,
            ),
            MemeStudioCategory.visibleFor(MemeMode.IMAGE),
        )
    }
}
