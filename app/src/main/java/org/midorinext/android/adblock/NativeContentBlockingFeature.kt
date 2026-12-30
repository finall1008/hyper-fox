package org.midorinext.android.adblock

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import mozilla.components.browser.state.store.BrowserStore
import mozilla.components.concept.engine.EngineSession
import mozilla.components.lib.state.ext.flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Observes GeckoView's native Enhanced Tracking Protection (ETP) events on active browser
 * sessions to maintain aggregate blocked-tracker statistics without any Rust/JNI bridge.
 */
@Singleton
class NativeContentBlockingFeature @Inject constructor(
    private val store: BrowserStore,
    private val statistics: dagger.Lazy<BlockingStatistics>,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val trackingObservers = mutableMapOf<EngineSession, EngineSession.Observer>()
    private var started = false
    val ready: Deferred<Unit> = CompletableDeferred(Unit)

    fun start() {
        if (started) return
        started = true
        scope.launch {
            store.flow()
                .map { state ->
                    (state.tabs + state.customTabs)
                        .filterNot { it.content.private }
                        .mapNotNull { it.engineState.engineSession }
                        .toSet()
                }
                .distinctUntilChanged()
                .collect(::registerSessions)
        }
    }

    private fun registerSessions(regularSessions: Set<EngineSession>) {
        (trackingObservers.keys - regularSessions).forEach { session ->
            trackingObservers.remove(session)?.let(session::unregister)
        }
        (regularSessions - trackingObservers.keys).forEach { session ->
            val observer = TrackingStatisticsObserver { statistics.get().recordBlocked() }
            trackingObservers[session] = observer
            session.register(observer)
        }
    }

    suspend fun awaitConfiguration(@Suppress("UNUSED_PARAMETER") config: AdBlockConfiguration): Boolean = true
}
