package org.midorinext.android.ui.sync

import androidx.compose.runtime.compositionLocalOf

enum class SyncEngineType {
    BOOKMARKS,
    HISTORY,
    TABS,
    PASSWORDS,
    AUTOFILL,
}

data class SyncedTabUi(
    val title: String,
    val url: String,
    val iconUrl: String? = null,
    val lastUsedMs: Long = 0L,
)

data class SyncedDeviceUi(
    val id: String,
    val name: String,
    val type: String, // "desktop" | "mobile" | "tablet"
    val tabs: List<SyncedTabUi>,
)

data class FirefoxSyncUiState(
    val signedIn: Boolean = false,
    val needsReauth: Boolean = false,
    val syncing: Boolean = false,
    val email: String = "",
    val displayName: String = "",
    val avatarUrl: String? = null,
    val deviceName: String = "",
    val lastSyncedAtMs: Long = 0L,
    val enabledEngines: Set<SyncEngineType> = SyncEngineType.entries.toSet(),
    val syncedDevices: List<SyncedDeviceUi> = emptyList(),
    val customServerUrl: String = "",
    val errorMessage: String? = null,
)

interface FirefoxSyncActions {
    fun signInWithWeb() = Unit
    fun pairWithQr() = Unit
    fun syncNow() = Unit
    fun refreshSyncedTabs() = Unit
    fun openSyncedTab(url: String) = Unit
    fun toggleEngine(engine: SyncEngineType, enabled: Boolean) = Unit
    fun updateDeviceName(name: String) = Unit
    fun updateCustomServer(url: String) = Unit
    fun signOut() = Unit

    companion object {
        val NoOp = object : FirefoxSyncActions {}
    }
}

val LocalFirefoxSyncUiState = compositionLocalOf { FirefoxSyncUiState() }
val LocalFirefoxSyncActions = compositionLocalOf<FirefoxSyncActions> { FirefoxSyncActions.NoOp }
