package org.midorinext.android.ui.browser.home

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.aritxonly.teak.common.material.TeakMaterialFineTuning
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.midorinext.android.newtab.HomeWallpaper

class HomeSurfaceTest {
    @Test
    fun imageAndCustomWallpapersFollowThemeWhileSolidColorsUseLuminance() {
        // Image / custom / none (solidColor == null) strictly follow resolved themeDark.
        assertFalse(resolveHomeDarkAppearance(solidColor = null, themeDark = false))
        assertTrue(resolveHomeDarkAppearance(solidColor = null, themeDark = true))

        // Built-in photographic wallpapers have no solidColor and therefore follow themeDark.
        listOf(HomeWallpaper.DEFAULT, HomeWallpaper.NATURE_01, HomeWallpaper.SPACE_01, HomeWallpaper.TRAVEL_01)
            .forEach { photo ->
                val solid = photo.color?.let(::Color)
                assertFalse("${photo.id} in light mode", resolveHomeDarkAppearance(solid, themeDark = false))
                assertTrue("${photo.id} in dark mode", resolveHomeDarkAppearance(solid, themeDark = true))
            }

        // Light solid colors stay light even when system/app theme is dark.
        listOf(
            HomeWallpaper.WHITE,
            HomeWallpaper.YELLOW,
            HomeWallpaper.MINT,
            HomeWallpaper.SKY,
            HomeWallpaper.PINK,
            HomeWallpaper.SAND,
            HomeWallpaper.CORAL,
        ).forEach { lightSolid ->
            val color = Color(lightSolid.color!!)
            assertFalse("${lightSolid.id} in light mode", resolveHomeDarkAppearance(color, themeDark = false))
            assertFalse("${lightSolid.id} in dark mode", resolveHomeDarkAppearance(color, themeDark = true))
        }

        // Dark solid colors stay dark even when system/app theme is light.
        listOf(
            HomeWallpaper.BLACK,
            HomeWallpaper.GRAY,
            HomeWallpaper.BLUE,
            HomeWallpaper.GREEN,
            HomeWallpaper.PURPLE,
            HomeWallpaper.RED,
            HomeWallpaper.TEAL,
            HomeWallpaper.BROWN,
        ).forEach { darkSolid ->
            val color = Color(darkSolid.color!!)
            assertTrue("${darkSolid.id} in light mode", resolveHomeDarkAppearance(color, themeDark = false))
            assertTrue("${darkSolid.id} in dark mode", resolveHomeDarkAppearance(color, themeDark = true))
        }
    }

    @Test
    fun homeCardGlassRecipeMatchesCardCornerRadiusAndRespectsRefractionToggle() {
        val enabled = homeCardGlassRecipe(TeakMaterialFineTuning.Default.copy(refractionEnabled = true))
        assertEquals(HomeCardCornerRadius, enabled.geometry.cornerRadius)
        assertTrue(enabled.refraction.enabled)
        assertTrue(enabled.blur.radiusMultiplier > 0f)

        val disabled = homeCardGlassRecipe(TeakMaterialFineTuning.Default.copy(refractionEnabled = false))
        assertEquals(HomeCardCornerRadius, disabled.geometry.cornerRadius)
        assertFalse(disabled.refraction.enabled)
    }

    @Test
    fun homeGlassTintsMatchAppearanceAndIncreaseOpacityWithoutBlur() {
        val tuning = TeakMaterialFineTuning.Default
        val lightBlur = homeCardGlassTint(isDark = false, blurEnabled = true, fineTuning = tuning)
        val lightFallback = homeCardGlassTint(isDark = false, blurEnabled = false, fineTuning = tuning)
        val darkBlur = homeCardGlassTint(isDark = true, blurEnabled = true, fineTuning = tuning)
        val darkFallback = homeCardGlassTint(isDark = true, blurEnabled = false, fineTuning = tuning)

        assertTrue(lightBlur.luminance() > 0.5f)
        assertTrue(darkBlur.luminance() < 0.2f)
        assertTrue(lightFallback.alpha > lightBlur.alpha)
        assertTrue(darkFallback.alpha > darkBlur.alpha)

        val controlBlur = homeControlGlassTint(isDark = false, blurEnabled = true, fineTuning = tuning)
        val controlFallback = homeControlGlassTint(isDark = false, blurEnabled = false, fineTuning = tuning)
        assertTrue(controlFallback.alpha > controlBlur.alpha)
    }
}
