package org.midorinext.android.adblock

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import mozilla.components.concept.engine.EngineSession
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lightweight coordinator exposing tracking protection settings changes for GeckoView native ETP.
 */
@Singleton
class DesktopHostFilter @Inject constructor(
    val settings: AdBlockSettings,
) {
    private val countsRevision = MutableStateFlow(0L)
    val changes = countsRevision.asStateFlow()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    init {
        scope.launch {
            settings.state.collect {
                countsRevision.update { it + 1 }
            }
        }
    }

    fun beginPage(@Suppress("UNUSED_PARAMETER") session: EngineSession, @Suppress("UNUSED_PARAMETER") url: String) = Unit

    fun blockedCount(@Suppress("UNUSED_PARAMETER") session: EngineSession?): Int = 0
}
