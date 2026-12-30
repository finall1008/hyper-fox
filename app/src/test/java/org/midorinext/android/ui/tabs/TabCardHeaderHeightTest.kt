package org.midorinext.android.ui.tabs

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TabCardHeaderHeightTest {
    @Test
    fun enforcesMinimumHeaderHeightAtDefaultAndCompactFontScales() {
        assertEquals(TabCardHeaderMinHeight, computeTabCardHeaderHeight(Density(density = 3f, fontScale = 0.85f)))
        assertEquals(TabCardHeaderMinHeight, computeTabCardHeaderHeight(Density(density = 3f, fontScale = 1.0f)))
    }

    @Test
    fun expandsHeaderHeightUniformlyForLargeFontScales() {
        val mediumDensity = Density(density = 3f, fontScale = 1.3f)
        val largeDensity = Density(density = 3f, fontScale = 1.5f)
        val extraLargeDensity = Density(density = 3f, fontScale = 2.0f)

        val medium = computeTabCardHeaderHeight(mediumDensity)
        val large = computeTabCardHeaderHeight(largeDensity)
        val extraLarge = computeTabCardHeaderHeight(extraLargeDensity)

        fun expectedTwoLineHeight(density: Density) = with(density) {
            TabCardTitleLineHeight.toDp() + TabCardSubtitleLineHeight.toDp() + TabCardHeaderVerticalPadding * 2
        }

        assertEquals(expectedTwoLineHeight(mediumDensity).value, medium.value, 0.01f)
        assertEquals(expectedTwoLineHeight(largeDensity).value, large.value, 0.01f)
        assertEquals(expectedTwoLineHeight(extraLargeDensity).value, extraLarge.value, 0.01f)
        assertTrue(medium > TabCardHeaderMinHeight)
        assertTrue(large > medium)
        assertTrue(extraLarge > large)
    }
}
