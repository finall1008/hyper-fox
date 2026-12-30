package org.midorinext.android.sync

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import org.midorinext.android.ui.sync.FirefoxSyncActions
import org.midorinext.android.ui.sync.FirefoxSyncUiState
import org.midorinext.android.ui.sync.SyncEngineType
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FxaSyncController @Inject constructor(
    private val syncManager: FxaSyncManager,
) : FirefoxSyncActions {
    val uiState: StateFlow<FirefoxSyncUiState> = syncManager.uiState
    val runtime: StateFlow<FxaSyncRuntime?> = syncManager.runtime
    val navigateToBrowserEvents: SharedFlow<Unit> = syncManager.navigateToBrowserEvents

    @Volatile
    private var qrScanLauncher: (() -> Unit)? = null

    fun bindQrScanLauncher(launcher: (() -> Unit)?) {
        qrScanLauncher = launcher
    }

    fun handleQrPairingUrl(pairingUrl: String) {
        syncManager.pairWithQrUrl(pairingUrl)
    }

    fun onWebChannelOAuthLogin() {
        syncManager.onWebChannelOAuthLogin()
    }

    override fun signInWithWeb() {
        syncManager.signInWithWeb()
    }

    override fun pairWithQr() {
        qrScanLauncher?.invoke()
    }

    override fun syncNow() {
        syncManager.syncNow()
    }

    override fun refreshSyncedTabs() {
        syncManager.refreshSyncedTabs()
    }

    override fun openSyncedTab(url: String) {
        syncManager.openSyncedTab(url)
    }

    override fun toggleEngine(engine: SyncEngineType, enabled: Boolean) {
        syncManager.toggleEngine(engine, enabled)
    }

    override fun updateDeviceName(name: String) {
        syncManager.updateDeviceName(name)
    }

    override fun updateCustomServer(url: String) {
        syncManager.updateCustomServer(url)
    }

    override fun signOut() {
        syncManager.signOut()
    }
}

@HiltViewModel
class FxaSyncViewModel @Inject constructor(
    val controller: FxaSyncController,
) : ViewModel() {
    val uiState: StateFlow<FirefoxSyncUiState> = controller.uiState
    val runtime: StateFlow<FxaSyncRuntime?> = controller.runtime
    val navigateToBrowserEvents: SharedFlow<Unit> = controller.navigateToBrowserEvents
    val actions: FirefoxSyncActions = controller

    fun handleQrPairingUrl(pairingUrl: String) = controller.handleQrPairingUrl(pairingUrl)

    fun onWebChannelOAuthLogin() = controller.onWebChannelOAuthLogin()
}
