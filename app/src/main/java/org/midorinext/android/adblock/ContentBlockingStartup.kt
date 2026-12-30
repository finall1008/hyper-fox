package org.midorinext.android.adblock

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import mozilla.components.browser.state.action.BrowserAction
import mozilla.components.browser.state.state.BrowserState
import mozilla.components.lib.state.Middleware
import mozilla.components.lib.state.Store

/**
 * Pure GeckoView native ETP requires no external native engine or WebExtension warmup,
 * so navigation is immediately ready.
 */
@Singleton
class ContentBlockingStartup @Inject constructor() {
    internal val canNavigate: Boolean = true

    internal fun markReady() = Unit

    suspend fun awaitReady() = Unit
}

class ContentBlockingStartupMiddleware(
    @Suppress("UNUSED_PARAMETER") startup: ContentBlockingStartup,
    @Suppress("UNUSED_PARAMETER") scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) : Middleware<BrowserState, BrowserAction> {
    override fun invoke(
        store: Store<BrowserState, BrowserAction>,
        next: (BrowserAction) -> Unit,
        action: BrowserAction,
    ) {
        next(action)
    }
}
