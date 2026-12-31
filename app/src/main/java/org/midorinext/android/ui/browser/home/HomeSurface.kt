package org.midorinext.android.ui.browser.home

import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.material.GlassGeometrySpec
import com.aritxonly.teak.common.material.GlassMaterialRecipe
import com.aritxonly.teak.common.material.TeakGlassRecipes
import com.aritxonly.teak.common.material.TeakMaterialFineTuning
import com.aritxonly.teak.common.material.softGlassTintColor
import org.midorinext.android.ui.animation.LocalReduceMotion
import org.midorinext.android.ui.animation.MidoriMotion
import kotlin.random.Random

internal const val HOME_CARD_CORNER_RADIUS_DP = 22f
internal val HomeCardCornerRadius = HOME_CARD_CORNER_RADIUS_DP.dp

/**
 * Resolves whether home foreground & glass surfaces should use dark appearance.
 * - Solid color built-in wallpaper: determined by the color's relative luminance (> 0.179 -> light).
 * - Image wallpaper (built-in or custom) & no wallpaper: follows the resolved theme (`themeDark`).
 */
internal fun resolveHomeDarkAppearance(
    solidColor: Color?,
    themeDark: Boolean,
): Boolean = if (solidColor != null) {
    solidColor.luminance() <= 0.179f
} else {
    themeDark
}

/**
 * Large-card soft-glow glass recipe tailored for 22dp continuous home cards:
 * creamy frosted blur, restrained edge refraction matching the 22dp corner SDF,
 * and a luminous specular rim highlight.
 */
internal fun homeCardGlassRecipe(fineTuning: TeakMaterialFineTuning): GlassMaterialRecipe {
    val tuning = fineTuning.normalized()
    val base = TeakGlassRecipes.bottomSheet(tuning)
    return base.copy(
        blur = base.blur.copy(
            radiusMultiplier = base.blur.radiusMultiplier * 0.24f,
        ),
        refraction = base.refraction.copy(
            enabled = tuning.refractionEnabled,
            height = 10.dp,
            amount = 7.dp,
            depthEffect = 0.28f,
            chromaticAberration = 0.4.dp,
        ),
        geometry = GlassGeometrySpec(cornerRadius = HomeCardCornerRadius),
        edgeOptics = base.edgeOptics.copy(
            rimWidth = 0.8.dp,
            highlightAlpha = 0.68f,
            darkHighlightMultiplier = 0.50f,
            fallbackWidth = 0.8.dp,
            fallbackLightAlpha = 0.55f,
            fallbackDarkAlpha = 0.28f,
        ),
    )
}

internal fun homeCardGlassTint(
    isDark: Boolean,
    blurEnabled: Boolean,
    fineTuning: TeakMaterialFineTuning,
): Color {
    val base = fineTuning.softGlassTintColor(isDark)
    val alpha = when {
        blurEnabled && isDark -> 0.64f
        blurEnabled -> 0.62f
        else -> 0.80f
    }
    return base.copy(alpha = alpha)
}

internal fun homeControlGlassTint(
    isDark: Boolean,
    blurEnabled: Boolean,
    fineTuning: TeakMaterialFineTuning,
): Color {
    val base = fineTuning.softGlassTintColor(isDark)
    val alpha = if (blurEnabled) 0.66f else 0.80f
    return base.copy(alpha = alpha)
}

@Composable
internal fun BoxScope.HomeSoftGlowSheen(isDark: Boolean) {
    Box(
        modifier = Modifier
            .matchParentSize()
            .background(
                Brush.linearGradient(
                    0f to Color.White.copy(alpha = if (isDark) 0.08f else 0.24f),
                    0.38f to Color.White.copy(alpha = 0f),
                    0.78f to Color.White.copy(alpha = 0f),
                    1f to Color.White.copy(alpha = if (isDark) 0.03f else 0.08f),
                ),
            ),
    )
}

internal fun Modifier.homeGrain(): Modifier = drawWithCache {
    val random = Random(41)
    val pixels = IntArray(128 * 128) {
        if (random.nextBoolean()) 0x05000000 else 0x05FFFFFF
    }
    val texture = Bitmap.createBitmap(pixels, 128, 128, Bitmap.Config.ARGB_8888).asImageBitmap()
    val brush = ShaderBrush(ImageShader(texture, TileMode.Repeated, TileMode.Repeated))
    onDrawBehind { drawRect(brush) }
}

@Composable
internal fun Modifier.homePressFeedback(interactions: MutableInteractionSource): Modifier {
    val pressed by interactions.collectIsPressedAsState()
    val reduceMotion = LocalReduceMotion.current
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduceMotion) 0.97f else 1f,
        animationSpec = if (reduceMotion) snap() else tween(
            durationMillis = if (pressed) 80 else MidoriMotion.SurfaceDurationMillis,
            easing = FastOutSlowInEasing,
        ),
        label = "home press",
    )
    return graphicsLayer { scaleX = scale; scaleY = scale }
}
