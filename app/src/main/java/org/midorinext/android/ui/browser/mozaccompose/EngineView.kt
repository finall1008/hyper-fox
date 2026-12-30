package org.midorinext.android.ui.browser.mozaccompose

import android.graphics.SurfaceTexture
import android.os.Build
import android.view.TextureView
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.FrameRateCategory
import androidx.compose.ui.Modifier
import androidx.compose.ui.preferredFrameRate
import androidx.compose.ui.viewinterop.AndroidView
import mozilla.components.concept.engine.Engine
import mozilla.components.concept.engine.EngineView
import org.mozilla.geckoview.GeckoView


@Composable
fun EngineView(
    engine: Engine,
    modifier: Modifier = Modifier,
    contextMenuGestureState: ContextMenuGestureState? = null,
    features: @Composable BoxScope.(EngineView) -> Unit = {},
) {
    var engineView: EngineView? by remember { mutableStateOf(null) }
    val latestFeatures by rememberUpdatedState(features)
    DisposableEffect(engineView, contextMenuGestureState) {
        val geckoView = engineView?.asView()?.let(::findGeckoView)
        geckoView?.setOnTouchListener(contextMenuGestureState?.let(::ContextMenuTouchListener))
        onDispose {
            geckoView?.setOnTouchListener(null)
            if (geckoView != null) contextMenuGestureState?.cancel()
        }
    }

    // GeckoView must receive the exact bounds allocated by Compose. Keeping this explicit avoids
    // a content-sized AndroidView when its caller provides only parent-data (for example weight).
    Box(modifier = modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier
                .matchParentSize()
                .preferredFrameRate(FrameRateCategory.High),
            factory = { context ->
                engine.createView(context).asView().apply {
                    this.isNestedScrollingEnabled = true
                    configureHighRefreshTextureBackend(this)
                }
            },
            update = { view ->
                engineView = view as EngineView
            }
        )

        engineView?.let {
            DisposableEffect(it) {
                org.midorinext.android.diagnostics.ScenarioMetrics.surface(it.asView())
                onDispose { org.midorinext.android.diagnostics.ScenarioMetrics.removeSurface(it.asView()) }
            }
            latestFeatures(it)
        }
    }
}

/**
 * Configures GeckoView's TextureView backend for smooth 120Hz scrolling on Android 15+/HyperOS:
 * 1. Switches GeckoView to TextureView so Compose layout and liquid-glass backdrop sampling work.
 * 2. Wraps GeckoView's internal [TextureView.SurfaceTextureListener] to suppress its per-frame
 *    `onSurfaceTextureUpdated` -> `new Surface(st)` + blocking `syncResumeResizeCompositor()`
 *    round-trip whenever the same [SurfaceTexture] instance is still attached.
 * 3. Votes [View.REQUESTED_FRAME_RATE_CATEGORY_HIGH] on API 35+ on the view subtree (including
 *    the leaf [TextureView], since frame-rate requests do not automatically propagate to children)
 *    so Adaptive Refresh Rate does not clamp APZ flings down to 60Hz after touch boost expires.
 */
internal fun configureHighRefreshTextureBackend(rootView: View) {
    val geckoView = findGeckoView(rootView)
    geckoView?.setViewBackend(GeckoView.BACKEND_TEXTURE_VIEW)
    applyHighRefreshRateToSubtree(rootView)
    if (geckoView != null) {
        installTextureViewGuard(geckoView)
        geckoView.setOnHierarchyChangeListener(
            object : ViewGroup.OnHierarchyChangeListener {
                override fun onChildViewAdded(parent: View?, child: View?) {
                    if (child != null) {
                        applyHighRefreshRateToSubtree(child)
                        installTextureViewGuard(child)
                    }
                }

                override fun onChildViewRemoved(parent: View?, child: View?) = Unit
            },
        )
    }
}

/**
 * Reports Gecko APZ scroll velocity (px/s) to Android 15+ Adaptive Refresh Rate so flings retain
 * 120Hz even after touch boost ends and smoothly step down as deceleration completes.
 */
internal fun reportEngineScrollVelocity(engineView: EngineView?, velocityPxPerSec: Float) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
    val root = engineView?.asView() ?: return
    val clamped = velocityPxPerSec.coerceAtLeast(0f)
    if (!clamped.isFinite()) return
    root.frameContentVelocity = clamped
    findTextureViewInSubtree(root)?.frameContentVelocity = clamped
}

private fun applyHighRefreshRateToSubtree(view: View) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
    view.requestedFrameRate = View.REQUESTED_FRAME_RATE_CATEGORY_HIGH
    if (view is ViewGroup) {
        for (i in 0 until view.childCount) {
            applyHighRefreshRateToSubtree(view.getChildAt(i))
        }
    }
}

private fun installTextureViewGuard(view: View) {
    val textureView = findTextureViewInSubtree(view) ?: return
    val existing = textureView.surfaceTextureListener ?: return
    if (existing is GuardedSurfaceTextureListener) return
    textureView.surfaceTextureListener = GuardedSurfaceTextureListener(
        delegate = existing,
        initialSurfaceTexture = textureView.surfaceTexture,
    )
}

internal class GuardedSurfaceTextureListener(
    private val delegate: TextureView.SurfaceTextureListener,
    initialSurfaceTexture: SurfaceTexture? = null,
) : TextureView.SurfaceTextureListener {
    private var activeSurfaceTexture: SurfaceTexture? = initialSurfaceTexture

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        activeSurfaceTexture = surface
        delegate.onSurfaceTextureAvailable(surface, width, height)
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        activeSurfaceTexture = surface
        delegate.onSurfaceTextureSizeChanged(surface, width, height)
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        if (activeSurfaceTexture === surface) {
            activeSurfaceTexture = null
        }
        return delegate.onSurfaceTextureDestroyed(surface)
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {
        // GeckoView's SurfaceViewWrapper creates a fresh Surface and calls
        // syncResumeResizeCompositor() on every onSurfaceTextureUpdated tick. Only forward when
        // the backing SurfaceTexture identity actually changed.
        if (surface !== activeSurfaceTexture) {
            activeSurfaceTexture = surface
            delegate.onSurfaceTextureUpdated(surface)
        }
    }
}

private fun findTextureViewInSubtree(view: View): TextureView? = when (view) {
    is TextureView -> view
    is ViewGroup -> (0 until view.childCount).firstNotNullOfOrNull { findTextureViewInSubtree(view.getChildAt(it)) }
    else -> null
}

private fun findGeckoView(view: View): GeckoView? = when (view) {
    is GeckoView -> view
    is ViewGroup -> (0 until view.childCount).firstNotNullOfOrNull { findGeckoView(view.getChildAt(it)) }
    else -> null
}
