package org.midorinext.android.ui.browser.mozaccompose

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import mozilla.components.concept.engine.EngineSession
import mozilla.components.concept.engine.EngineView
import mozilla.components.concept.engine.permission.PermissionRequest
import org.midorinext.android.ui.browser.toolbar.BrowserToolbarState
import kotlin.math.hypot

class SessionScrollObserver(
    private val toolbarState: BrowserToolbarState,
    private val engineViewProvider: () -> EngineView? = { null },
    private val onScrollActivity: () -> Unit = {},
) : EngineSession.Observer {
    private var lastScrollX: Int = 0
    private var lastScrollY: Int = 0
    private var lastEventTimeNs: Long = 0L

    override fun onScrollChange(scrollX: Int, scrollY: Int) {
        super.onScrollChange(scrollX, scrollY)
        if (scrollY == 0) {
            toolbarState.updateVisibility(true)
        }
        val nowNs = SystemClock.elapsedRealtimeNanos()
        val prevNs = lastEventTimeNs
        if (prevNs != 0L) {
            val dtSec = (nowNs - prevNs) / 1_000_000_000f
            if (dtSec in 0.001f..0.25f) {
                val distPx = hypot((scrollX - lastScrollX).toFloat(), (scrollY - lastScrollY).toFloat())
                if (distPx > 0f) {
                    reportEngineScrollVelocity(engineViewProvider(), distPx / dtSec)
                }
            }
        }
        lastScrollX = scrollX
        lastScrollY = scrollY
        lastEventTimeNs = nowNs
        onScrollActivity()
    }

    override fun onAppPermissionRequest(permissionRequest: PermissionRequest) = Unit
    override fun onContentPermissionRequest(permissionRequest: PermissionRequest) = Unit
}

@Composable
fun ToolbarAlwaysVisibleWhenScrolledToTopFeature(
    toolbarState: BrowserToolbarState,
    session: EngineSession?,
    engineView: EngineView? = null,
    onScrollActivity: () -> Unit = {},
) {
    val latestEngineView = androidx.compose.runtime.rememberUpdatedState(engineView)
    val latestOnScrollActivity = androidx.compose.runtime.rememberUpdatedState(onScrollActivity)
    val scrollObserver = remember(toolbarState) {
        SessionScrollObserver(
            toolbarState = toolbarState,
            engineViewProvider = { latestEngineView.value },
            onScrollActivity = { latestOnScrollActivity.value() },
        )
    }
    DisposableEffect(session, scrollObserver) {
        session?.register(scrollObserver)
        onDispose {
            session?.unregister(scrollObserver)
        }
    }
}
