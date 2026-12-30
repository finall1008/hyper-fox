package org.midorinext.android.ui.browser

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PageTopColorSamplerTest {

    @Test
    fun extractsDominantColorIgnoringSmallTextArtifacts() {
        val width = 24
        val rows = 2
        val bgArgb = 0xFFEEEEEE.toInt()
        val textArgb = 0xFF222222.toInt()
        val pixels = IntArray(width * rows) { bgArgb }
        // Inject a few dark pixels simulating a small top-bar icon or text.
        pixels[5] = textArgb
        pixels[6] = textArgb
        pixels[width + 5] = textArgb

        val sampled = extractTopEdgeColorFromPixels(pixels, width, rows)
        assertEquals(Color(0xFFEEEEEE), sampled)
    }

    @Test
    fun averagesSlightlyVaryingGradientShadesWithinDominantBucket() {
        val width = 10
        val rows = 2
        val pixels = IntArray(width * rows) { index ->
            if (index % 2 == 0) 0xFF102030.toInt() else 0xFF142434.toInt()
        }

        val sampled = extractTopEdgeColorFromPixels(pixels, width, rows)
        assertEquals(Color(red = 0x12, green = 0x22, blue = 0x32, alpha = 255), sampled)
    }

    @Test
    fun returnsNullWhenAllSampledPixelsAreTransparent() {
        val pixels = IntArray(24 * 2) { 0x00FFFFFF }
        assertNull(extractTopEdgeColorFromPixels(pixels, 24, 2))
    }
}
