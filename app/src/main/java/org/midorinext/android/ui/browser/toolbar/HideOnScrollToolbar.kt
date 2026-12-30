package org.midorinext.android.ui.browser.toolbar

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aritxonly.teak.common.material.LocalTeakBackdrop
import mozilla.components.concept.engine.EngineView
import org.midorinext.android.preferences.app.ToolbarPosition
import org.midorinext.android.ui.animation.reduceMotionRequested
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import kotlin.math.roundToInt

@Composable
fun HideOnScrollToolbar(
    toolbarState: BrowserToolbarState,
    toolbar: @Composable (Modifier) -> Unit,
    engineView: EngineView?,
    modifier: Modifier = Modifier,
    isFullScreen: Boolean = false,
    toolbarHeight: Dp = ToolbarHeight,
    lock: () -> Boolean = { false },
    contentBackdrop: LayerBackdrop? = null,
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable (Modifier) -> Unit = {},
) {
    val toolbarPosition by toolbarState.toolbarPosition.collectAsStateWithLifecycle()
    val shouldHideOnScroll by toolbarState.shouldHideOnScroll.collectAsStateWithLifecycle()

    val nestedScrollConnection = rememberThresholdNestedScrollConnection(
        onScroll = { sign ->
            if (engineView?.canScrollVerticallyUp() == false && engineView.canScrollVerticallyDown() == false) {
                toolbarState.updateVisibility(true)
            } else {
                toolbarState.updateVisibility(sign == 1f)
            }
        },
        scrollThreshold = 5,
        consecutiveThreshold = 4,
    )

    val contentModifier = if (!isFullScreen && !lock() && shouldHideOnScroll) {
        Modifier.nestedScroll(nestedScrollConnection).pointerInput(nestedScrollConnection) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                nestedScrollConnection.resetGesture()
            }
        }
    } else {
        Modifier
    }

    val dynamicToolbar = !isFullScreen && shouldHideOnScroll && !lock()
    val visible = !dynamicToolbar || toolbarState.visible || toolbarState.hasFocus
    val reduceMotion = reduceMotionRequested()
    val visibleFraction by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (reduceMotion) snap() else tween(durationMillis = 160),
        label = "scrollToolbarVisibility",
    )
    val atBottom = toolbarPosition == ToolbarPosition.BOTTOM
    val toolbarHeightPx = with(LocalDensity.current) { toolbarHeight.roundToPx() }
    val dynamicHeight = if (dynamicToolbar) toolbarHeightPx else 0

    DisposableEffect(engineView, dynamicHeight) {
        engineView?.setDynamicToolbarMaxHeight(dynamicHeight)
        onDispose {
            engineView?.setDynamicToolbarMaxHeight(0)
            engineView?.setVerticalClipping(0)
        }
    }
    SideEffect {
        engineView?.setVerticalClipping(
            if (dynamicToolbar) (-dynamicHeight * (1f - visibleFraction)).roundToInt() else 0,
        )
    }

    // Floating overlay mode: web content extends full-bleed behind the liquid-glass capsule
    // without hard bottom/top clipping so the backdrop refraction samples live web pixels.
    val viewportModifier = Modifier.fillMaxSize()

    Box(modifier = modifier.clipToBounds()) {
        // Recorded backdrop layer contains ONLY web/home content — never glass bars.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (contentBackdrop != null) Modifier.layerBackdrop(contentBackdrop) else Modifier),
        ) {
            content(viewportModifier.then(contentModifier))
        }

        // Floating liquid-glass chrome and overlays live strictly outside layerBackdrop.
        val resolvedBackdrop = contentBackdrop ?: LocalTeakBackdrop.current
        CompositionLocalProvider(LocalTeakBackdrop provides resolvedBackdrop) {
            if (!isFullScreen) {
                if (toolbarState.hasFocus) {
                    toolbar(Modifier.fillMaxSize().zIndex(3f))
                } else if (dynamicToolbar) {
                    DrawAnimatedToolbar(
                        visibleFraction = visibleFraction,
                        toolbarPosition = toolbarPosition,
                        toolbar = toolbar,
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(if (atBottom) Alignment.BottomCenter else Alignment.TopCenter)
                            .zIndex(2f),
                    )
                } else {
                    toolbar(
                        Modifier
                            .fillMaxWidth()
                            .align(if (atBottom) Alignment.BottomCenter else Alignment.TopCenter)
                            .zIndex(2f),
                    )
                }
            }
            overlay()
        }
    }
}

@Composable
private fun DrawAnimatedToolbar(
    visibleFraction: Float,
    toolbarPosition: ToolbarPosition,
    toolbar: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
) {
    val direction = if (toolbarPosition == ToolbarPosition.BOTTOM) 1f else -1f

    // A fully hidden composable still participates in hit testing even with alpha = 0.
    if (visibleFraction > 0.01f) {
        toolbar(
            modifier.graphicsLayer {
                translationY = direction * size.height * (1f - visibleFraction)
                alpha = visibleFraction
            },
        )
    }
}
