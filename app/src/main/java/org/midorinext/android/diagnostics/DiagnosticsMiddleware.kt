package org.midorinext.android.diagnostics

import mozilla.components.browser.state.action.BrowserAction
import mozilla.components.browser.state.action.DownloadAction
import mozilla.components.browser.state.state.BrowserState
import mozilla.components.browser.state.state.content.DownloadState
import mozilla.components.lib.state.Middleware
import mozilla.components.lib.state.Store

class DiagnosticsMiddleware : Middleware<BrowserState, BrowserAction> {
    override fun invoke(
        store: Store<BrowserState, BrowserAction>,
        next: (BrowserAction) -> Unit,
        action: BrowserAction,
    ) {
        val downloadFailed = action is DownloadAction.UpdateDownloadAction &&
            action.download.status == DownloadState.Status.FAILED &&
            store.state.downloads[action.download.id]?.status != DownloadState.Status.FAILED
        next(action)
        if (downloadFailed) DiagnosticsErrors.downloadFailed()
        DiagnosticsRuntime.tabs(store.state.tabs.size + store.state.customTabs.size)
    }
}
