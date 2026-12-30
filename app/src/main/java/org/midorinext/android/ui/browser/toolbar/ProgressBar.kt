package org.midorinext.android.ui.browser.toolbar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import com.kyant.shapes.Capsule
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ProgressBar(
    loadingProgress: Float,
    modifier: Modifier = Modifier,
) {
    val active = loadingProgress > 0f && loadingProgress < 0.999f
    val alpha by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(durationMillis = 180),
        label = "toolbarProgressAlpha",
    )
    val animatedProgress by animateFloatAsState(
        targetValue = loadingProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 120),
        label = "toolbarProgressFraction",
    )
    if (alpha > 0.01f) {
        Box(
            modifier = modifier
                .clip(Capsule())
                .graphicsLayer { this.alpha = alpha },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(animatedProgress.coerceAtLeast(0.05f))
                    .clip(Capsule())
                    .background(MiuixTheme.colorScheme.primary),
            )
        }
    }
}
