package org.midorinext.android.ui.extensions

import android.util.Log
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import com.aritxonly.teak.common.modal.MiuixBottomSheet
import com.aritxonly.teak.common.modal.SheetHeight
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import mozilla.components.browser.state.action.WebExtensionAction
import mozilla.components.browser.state.selector.selectedTab
import mozilla.components.browser.state.store.BrowserStore
import mozilla.components.concept.engine.Engine
import mozilla.components.concept.engine.EngineSession
import mozilla.components.concept.engine.EngineView
import mozilla.components.concept.engine.window.WindowRequest
import mozilla.components.feature.tabs.TabsUseCases
import mozilla.components.lib.state.ext.flow
import org.midorinext.android.R
import org.mozilla.geckoview.GeckoView
import top.yukonga.miuix.kmp.theme.MiuixTheme
import javax.inject.Inject
import javax.inject.Singleton

data class ActiveExtensionPopup(
    val extensionId: String,
    val title: String,
    val session: EngineSession,
)

/**
 * Application-scoped coordinator for triggering and dismissing WebExtension action popups.
 *
 * Lives outside navigation-graph ViewModels so triggering a popup right after navigating back
 * to the browser is never cancelled while the settings/extensions back stack pops.
 */
@Singleton
class ExtensionPopupCoordinator @Inject constructor(
    private val store: BrowserStore,
    private val tabsUseCases: TabsUseCases,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var pendingTriggerJob: Job? = null

    fun requestPopup(addonId: String, delayMs: Long = 0L) {
        pendingTriggerJob?.cancel()
        pendingTriggerJob = scope.launch {
            if (delayMs > 0L) delay(delayMs)
            // Dismiss any stale popup session before opening a new one.
            store.state.extensions.values
                .filter { it.popupSession != null }
                .forEach { ext ->
                    dismissPopup(ext.id, ext.popupSession)
                }

            val state = store.state
            val tabExt = state.selectedTab?.extensionState?.get(addonId)
            val globalExt = state.extensions[addonId]
            val action = tabExt?.browserAction
                ?: globalExt?.browserAction
                ?: tabExt?.pageAction
                ?: globalExt?.pageAction

            if (action == null) {
                Log.w(TAG, "No browserAction/pageAction found for extension $addonId")
                return@launch
            }
            runCatching { action.onClick.invoke() }
                .onFailure { Log.e(TAG, "Failed to invoke extension action for $addonId", it) }
        }
    }

    fun dismissPopup(extensionId: String, session: EngineSession?) {
        store.dispatch(
            WebExtensionAction.UpdatePopupSessionAction(
                extensionId = extensionId,
                popupSession = null,
            ),
        )
        runCatching { session?.close() }
    }

    fun openExternalUrl(url: String) {
        if (url.isBlank() || url == "about:blank") return
        val private = store.state.selectedTab?.content?.private == true
        tabsUseCases.addTab(
            url = url,
            selectTab = true,
            private = private,
        )
    }

    private companion object {
        const val TAG = "ExtensionPopup"
    }
}

@HiltViewModel
class ExtensionPopupViewModel @Inject constructor(
    val engine: Engine,
    store: BrowserStore,
    private val coordinator: ExtensionPopupCoordinator,
) : ViewModel() {

    val activePopup: StateFlow<ActiveExtensionPopup?> = store.flow()
        .map { state ->
            state.extensions.values
                .firstOrNull { it.popupSession != null }
                ?.let { ext ->
                    val session = ext.popupSession ?: return@let null
                    ActiveExtensionPopup(
                        extensionId = ext.id,
                        title = ext.name?.takeIf { it.isNotBlank() } ?: ext.id,
                        session = session,
                    )
                }
        }
        .distinctUntilChanged { old, new ->
            old?.extensionId == new?.extensionId && old?.session === new?.session
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null,
        )

    fun dismiss(popup: ActiveExtensionPopup) {
        coordinator.dismissPopup(popup.extensionId, popup.session)
    }

    fun openExternalUrl(url: String) {
        coordinator.openExternalUrl(url)
    }
}

@Composable
fun ExtensionPopupSheet(
    onNavigateToBrowser: () -> Unit,
    viewModel: ExtensionPopupViewModel = hiltViewModel(),
) {
    val activePopup by viewModel.activePopup.collectAsStateWithLifecycle()
    var retainedPopup by remember { mutableStateOf<ActiveExtensionPopup?>(null) }
    if (activePopup != null) {
        retainedPopup = activePopup
    }

    val displayed = retainedPopup ?: return
    val colors = MiuixTheme.colorScheme
    val layoutDirection = LocalLayoutDirection.current

    // Keep track of the EngineView so we always release it before the popup session closes.
    var popupEngineView by remember { mutableStateOf<EngineView?>(null) }

    DisposableEffect(activePopup?.session) {
        val current = activePopup
        val session = current?.session
        if (current == null || session == null) {
            return@DisposableEffect onDispose {}
        }
        val observer = object : EngineSession.Observer {
            override fun onWindowRequest(windowRequest: WindowRequest) {
                when (windowRequest.type) {
                    WindowRequest.Type.CLOSE -> {
                        popupEngineView?.release()
                        viewModel.dismiss(current)
                    }
                    WindowRequest.Type.OPEN -> {
                        val targetUrl = windowRequest.url
                        popupEngineView?.release()
                        viewModel.dismiss(current)
                        if (targetUrl.isNotBlank() && targetUrl != "about:blank") {
                            viewModel.openExternalUrl(targetUrl)
                            onNavigateToBrowser()
                        }
                    }
                }
            }
        }
        session.register(observer)
        onDispose {
            session.unregister(observer)
        }
    }

    MiuixBottomSheet(
        show = activePopup != null,
        title = displayed.title,
        endAction = {
            IconButton(
                onClick = {
                    val toClose = activePopup ?: retainedPopup
                    popupEngineView?.release()
                    if (toClose != null) viewModel.dismiss(toClose)
                },
            ) {
                Icon(
                    painter = painterResource(R.drawable.icons_close),
                    contentDescription = stringResource(R.string.cancel),
                    tint = colors.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
        onDismissRequest = {
            val toClose = activePopup ?: retainedPopup
            popupEngineView?.release()
            if (toClose != null) viewModel.dismiss(toClose)
        },
        onDismissFinished = {
            if (activePopup == null) {
                popupEngineView?.release()
                popupEngineView = null
                retainedPopup = null
            }
        },
        sheetHeight = SheetHeight.MEDIUM,
        contentFadeHeight = 0.dp,
        modifier = Modifier.testTag("extension_popup_sheet"),
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = padding.calculateStartPadding(layoutDirection) + 12.dp,
                    end = padding.calculateEndPadding(layoutDirection) + 12.dp,
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding() + 10.dp,
                )
                .clip(TeakContinuousCornerShape(20.dp))
                .background(colors.surfaceContainer),
        ) {
            val renderSession = activePopup?.session
            if (renderSession != null) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        viewModel.engine.createView(context).asView().apply {
                            isNestedScrollingEnabled = true
                            findPopupGeckoView(this)?.setViewBackend(GeckoView.BACKEND_TEXTURE_VIEW)
                        }
                    },
                    update = { view ->
                        val ev = view as EngineView
                        popupEngineView = ev
                        ev.render(renderSession)
                    },
                    onRelease = { view ->
                        runCatching { (view as EngineView).release() }
                        if (popupEngineView === view) popupEngineView = null
                    },
                )
            }
        }
    }
}

private fun findPopupGeckoView(view: View): GeckoView? = when (view) {
    is GeckoView -> view
    is ViewGroup -> (0 until view.childCount).firstNotNullOfOrNull { findPopupGeckoView(view.getChildAt(it)) }
    else -> null
}
