package org.midorinext.android.sync

import android.content.Context
import android.util.Log
import androidx.lifecycle.ProcessLifecycleOwner
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import mozilla.appservices.fxaclient.FxaConfig
import mozilla.components.browser.state.store.BrowserStore
import mozilla.components.browser.storage.sync.PlacesBookmarksStorage
import mozilla.components.browser.storage.sync.PlacesHistoryStorage
import mozilla.components.browser.storage.sync.RemoteTabsStorage
import mozilla.components.browser.storage.sync.SyncedDeviceTabs
import mozilla.components.concept.engine.EngineSession
import mozilla.components.concept.engine.request.RequestInterceptor
import mozilla.components.concept.sync.AccountObserver
import mozilla.components.concept.sync.AuthType
import mozilla.components.concept.sync.DeviceType
import mozilla.components.concept.sync.OAuthAccount
import mozilla.components.concept.sync.Profile
import mozilla.components.concept.sync.SyncEngine
import mozilla.components.feature.accounts.FirefoxAccountsAuthFeature
import mozilla.components.feature.syncedtabs.storage.SyncedTabsStorage
import mozilla.components.feature.tabs.TabsUseCases
import mozilla.components.service.fxa.FxaService
import mozilla.components.service.fxa.manager.FxaAccountManager
import mozilla.components.service.fxa.manager.SCOPE_PROFILE
import mozilla.components.service.fxa.manager.SCOPE_SESSION
import mozilla.components.service.fxa.manager.SCOPE_SYNC
import mozilla.components.service.fxa.manager.SyncEnginesStorage
import mozilla.components.service.fxa.store.SyncStore
import mozilla.components.service.fxa.store.SyncStoreSupport
import mozilla.components.service.fxa.sync.GlobalSyncableStoreProvider
import mozilla.components.service.fxa.sync.SyncReason
import mozilla.components.service.fxa.sync.SyncStatusObserver
import mozilla.components.service.sync.autofill.AutofillCreditCardsAddressesStorage
import mozilla.components.service.sync.logins.SyncableLoginsStorage
import org.midorinext.android.diagnostics.DiagnosticsCrashReporting
import org.midorinext.android.storage.bookmarks.BookmarksRepository
import org.midorinext.android.storage.history.HistoryRepository
import org.midorinext.android.ui.sync.FirefoxSyncUiState
import org.midorinext.android.ui.sync.SyncEngineType
import org.midorinext.android.ui.sync.SyncedDeviceUi
import org.midorinext.android.ui.sync.SyncedTabUi
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton

data class FxaSyncRuntime(
    val serverConfig: FxaConfig,
    val accountManager: FxaAccountManager,
    val syncStore: SyncStore,
    private val syncedTabsStorageProvider: Lazy<SyncedTabsStorage>,
    val authFeature: FirefoxAccountsAuthFeature,
) {
    val syncedTabsStorage: SyncedTabsStorage
        get() = syncedTabsStorageProvider.value

    fun stopSyncedTabsIfInitialized() {
        if (syncedTabsStorageProvider.isInitialized()) {
            syncedTabsStorageProvider.value.stop()
        }
    }
}

@Singleton
class FxaSyncManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferencesStore: FxaPreferencesStore,
    private val placesHistoryStorage: dagger.Lazy<PlacesHistoryStorage>,
    private val placesBookmarksStorage: dagger.Lazy<PlacesBookmarksStorage>,
    private val remoteTabsStorage: dagger.Lazy<RemoteTabsStorage>,
    private val loginsStorage: dagger.Lazy<SyncableLoginsStorage>,
    private val autofillStorage: dagger.Lazy<AutofillCreditCardsAddressesStorage>,
    private val bookmarksRepository: dagger.Lazy<BookmarksRepository>,
    private val historyRepository: dagger.Lazy<HistoryRepository>,
    private val browserStore: dagger.Lazy<BrowserStore>,
    private val tabsUseCases: dagger.Lazy<TabsUseCases>,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val storesConfigured = AtomicBoolean(false)
    private val started = AtomicBoolean(false)
    private val foregroundStarted = AtomicBoolean(false)
    private val runtimeLock = Any()
    private val activeAuthTabId = AtomicReference<String?>(null)

    private val _runtime = MutableStateFlow<FxaSyncRuntime?>(null)
    val runtime: StateFlow<FxaSyncRuntime?> = _runtime.asStateFlow()

    private val _uiState = MutableStateFlow(
        FirefoxSyncUiState(
            deviceName = preferencesStore.getDeviceName() ?: HyperFoxFxaConfig.defaultDeviceName(),
            lastSyncedAtMs = preferencesStore.getLastSyncedAtMs(),
            enabledEngines = readEnabledEngines(),
            customServerUrl = preferencesStore.getCustomServerUrl(),
        ),
    )
    val uiState: StateFlow<FirefoxSyncUiState> = _uiState.asStateFlow()

    private val _navigateToBrowserEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val navigateToBrowserEvents: SharedFlow<Unit> = _navigateToBrowserEvents.asSharedFlow()

    private val syncStatusObserver = object : SyncStatusObserver {
        override fun onStarted() {
            _uiState.update { it.copy(syncing = true, errorMessage = null) }
        }

        override fun onIdle() {
            val now = System.currentTimeMillis()
            preferencesStore.setLastSyncedAtMs(now)
            bookmarksRepository.get().notifyChanged()
            historyRepository.get().notifyChanged()
            _uiState.update {
                it.copy(
                    syncing = false,
                    lastSyncedAtMs = now,
                    enabledEngines = readEnabledEngines(),
                    errorMessage = null,
                )
            }
            scope.launch { refreshSyncedTabsInternal() }
        }

        override fun onError(error: Exception?) {
            Log.w(TAG, "Firefox Sync finished with error", error)
            _uiState.update {
                it.copy(
                    syncing = false,
                    errorMessage = error?.localizedMessage ?: "Sync failed",
                )
            }
        }
    }

    private val accountObserver = object : AccountObserver {
        override fun onReady(authenticatedAccount: OAuthAccount?) {
            if (authenticatedAccount != null && foregroundStarted.get()) {
                currentRuntime()?.syncedTabsStorage?.start()
            }
            syncAccountSnapshot()
            if (authenticatedAccount != null && foregroundStarted.get()) {
                scope.launch { refreshSyncedTabsInternal() }
            }
        }

        override fun onAuthenticated(account: OAuthAccount, authType: AuthType) {
            if (foregroundStarted.get()) {
                currentRuntime()?.syncedTabsStorage?.start()
            }
            closePendingAuthTab()
            syncAccountSnapshot()
            scope.launch {
                runCatching { account.deviceConstellation().refreshDevices() }
                if (foregroundStarted.get()) {
                    refreshSyncedTabsInternal()
                }
                syncAccountSnapshot()
            }
        }

        override fun onProfileUpdated(profile: Profile) {
            val email = profile.email.orEmpty()
            _uiState.update {
                it.copy(
                    signedIn = true,
                    email = email,
                    displayName = profile.displayName?.takeIf { name -> name.isNotBlank() } ?: email,
                    avatarUrl = profile.avatar?.url?.takeIf { url -> url.isNotBlank() },
                )
            }
        }

        override fun onAuthenticationProblems() {
            _uiState.update {
                it.copy(
                    signedIn = true,
                    needsReauth = true,
                    syncing = false,
                )
            }
        }

        override fun onLoggedOut() {
            currentRuntime()?.stopSyncedTabsIfInitialized()
            closePendingAuthTab()
            _uiState.update {
                FirefoxSyncUiState(
                    signedIn = false,
                    needsReauth = false,
                    syncing = false,
                    deviceName = preferencesStore.getDeviceName() ?: HyperFoxFxaConfig.defaultDeviceName(),
                    lastSyncedAtMs = 0L,
                    enabledEngines = readEnabledEngines(),
                    syncedDevices = emptyList(),
                    customServerUrl = preferencesStore.getCustomServerUrl(),
                    errorMessage = null,
                )
            }
        }
    }

    fun configureSyncableStores() {
        if (!storesConfigured.compareAndSet(false, true)) return
        GlobalSyncableStoreProvider.configureStore(
            storePair = SyncEngine.History to lazy { placesHistoryStorage.get() },
        )
        GlobalSyncableStoreProvider.configureStore(
            storePair = SyncEngine.Bookmarks to lazy { placesBookmarksStorage.get() },
        )
        GlobalSyncableStoreProvider.configureStore(
            storePair = SyncEngine.Tabs to lazy { remoteTabsStorage.get() },
        )
        GlobalSyncableStoreProvider.configureStore(
            storePair = SyncEngine.Passwords to lazy { loginsStorage.get() },
            keyProvider = lazy { loginsStorage.get().crypto },
        )
        GlobalSyncableStoreProvider.configureStore(
            storePair = SyncEngine.CreditCards to lazy { autofillStorage.get() },
            keyProvider = lazy { autofillStorage.get().crypto },
        )
        GlobalSyncableStoreProvider.configureStore(
            storePair = SyncEngine.Addresses to lazy { autofillStorage.get() },
        )
    }

    fun start() {
        foregroundStarted.set(true)
        configureSyncableStores()
        val rt = ensureRuntime()
        if (!started.compareAndSet(false, true)) {
            if (rt.accountManager.authenticatedAccount() != null) {
                rt.syncedTabsStorage.start()
            }
            return
        }
        scope.launch {
            startRuntime(rt, attachForeground = true)
        }
    }

    /**
     * Synchronous initialization hook for [org.midorinext.android.mozac.BrowserWorkerFactory]
     * when WorkManager cold-starts background sync workers outside the UI flow.
     */
    suspend fun ensureReadyForBackgroundWorker() {
        configureSyncableStores()
        val rt = ensureRuntime()
        if (started.compareAndSet(false, true)) {
            startRuntime(rt, attachForeground = false)
        }
    }

    fun currentRuntime(): FxaSyncRuntime? = _runtime.value

    fun isProtectedFxaUrl(uri: String): Boolean =
        HyperFoxFxaConfig.isProtectedFxaUrl(uri, preferencesStore.getCustomServerUrl())

    fun interceptAuthRequest(
        engineSession: EngineSession,
        uri: String,
        lastUri: String?,
        hasUserGesture: Boolean,
        isSameDomain: Boolean,
        isRedirect: Boolean,
        isDirectNavigation: Boolean,
        isSubframeRequest: Boolean,
    ): RequestInterceptor.InterceptionResponse? {
        val rt = _runtime.value ?: return null
        return rt.authFeature.interceptor.onLoadRequest(
            engineSession = engineSession,
            uri = uri,
            lastUri = lastUri,
            hasUserGesture = hasUserGesture,
            isSameDomain = isSameDomain,
            isRedirect = isRedirect,
            isDirectNavigation = isDirectNavigation,
            isSubframeRequest = isSubframeRequest,
        )
    }

    fun signInWithWeb() {
        scope.launch {
            val rt = ensureStartedRuntime()
            _uiState.update { it.copy(errorMessage = null) }
            withContext(Dispatchers.Main) {
                rt.authFeature.beginAuthentication(
                    context = context,
                    entrypoint = HyperFoxFxaEntryPoint.SettingsMenu,
                    service = FxaService.Sync.identifier,
                    scopes = DEFAULT_AUTH_SCOPES,
                )
            }
        }
    }

    fun pairWithQrUrl(pairingUrl: String) {
        val customServer = preferencesStore.getCustomServerUrl()
        if (!HyperFoxFxaConfig.isValidPairingUrl(pairingUrl, customServer)) {
            _uiState.update { it.copy(errorMessage = "Invalid Firefox pairing QR code") }
            return
        }
        scope.launch {
            val rt = ensureStartedRuntime()
            _uiState.update { it.copy(errorMessage = null) }
            withContext(Dispatchers.Main) {
                rt.authFeature.beginPairingAuthentication(
                    context = context,
                    pairingUrl = pairingUrl.trim(),
                    entrypoint = HyperFoxFxaEntryPoint.QrPairing,
                    service = FxaService.Sync.identifier,
                    scopes = DEFAULT_AUTH_SCOPES,
                )
            }
        }
    }

    fun syncNow() {
        scope.launch {
            val rt = ensureStartedRuntime()
            _uiState.update { it.copy(syncing = true, errorMessage = null) }
            runCatching {
                rt.accountManager.syncNow(SyncReason.User)
            }.onFailure { error ->
                Log.w(TAG, "Manual sync failed", error)
                _uiState.update {
                    it.copy(syncing = false, errorMessage = error.localizedMessage ?: "Sync failed")
                }
            }
        }
    }

    fun refreshSyncedTabs() {
        scope.launch {
            ensureStartedRuntime()
            refreshSyncedTabsInternal()
        }
    }

    fun openSyncedTab(url: String) {
        if (url.isBlank()) return
        scope.launch(Dispatchers.Main) {
            tabsUseCases.get().addTab(url = url, selectTab = true)
            _navigateToBrowserEvents.tryEmit(Unit)
        }
    }

    fun toggleEngine(engine: SyncEngineType, enabled: Boolean) {
        scope.launch {
            val rt = ensureStartedRuntime()
            val targets = engine.toMozillaEngines()
            _uiState.update { state ->
                val updated = if (enabled) state.enabledEngines + engine else state.enabledEngines - engine
                state.copy(enabledEngines = updated, errorMessage = null)
            }
            runCatching {
                for (target in targets) {
                    rt.accountManager.setEngineEnabled(target, enabled)
                }
                if (rt.accountManager.authenticatedAccount() != null) {
                    rt.accountManager.syncNow(SyncReason.EngineChange)
                }
            }.onFailure { error ->
                Log.w(TAG, "Failed to update sync engine $engine=$enabled", error)
                _uiState.update {
                    it.copy(
                        enabledEngines = readEnabledEngines(),
                        errorMessage = error.localizedMessage ?: "Failed to update sync setting",
                    )
                }
            }
        }
    }

    fun updateDeviceName(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        preferencesStore.setDeviceName(trimmed)
        _uiState.update { it.copy(deviceName = trimmed, errorMessage = null) }
        scope.launch {
            val rt = ensureStartedRuntime()
            val account = rt.accountManager.authenticatedAccount() ?: return@launch
            runCatching {
                account.deviceConstellation().setDeviceName(trimmed, context)
            }.onFailure { error ->
                Log.w(TAG, "Failed to update remote FxA device name", error)
                _uiState.update {
                    it.copy(errorMessage = error.localizedMessage ?: "Failed to rename device")
                }
            }
        }
    }

    fun updateCustomServer(url: String) {
        val normalized = HyperFoxFxaConfig.normalizeServerUrl(url)
        val previous = preferencesStore.getCustomServerUrl()
        preferencesStore.setCustomServerUrl(normalized)
        _uiState.update { it.copy(customServerUrl = normalized, errorMessage = null) }
        if (normalized == previous && _runtime.value != null) return
        scope.launch {
            rebuildRuntime()
        }
    }

    fun signOut() {
        scope.launch {
            val rt = _runtime.value ?: return@launch
            runCatching {
                rt.stopSyncedTabsIfInitialized()
                rt.accountManager.logout()
            }.onFailure { error ->
                Log.w(TAG, "Failed to sign out of Firefox Account", error)
                _uiState.update {
                    it.copy(errorMessage = error.localizedMessage ?: "Failed to sign out")
                }
            }
        }
    }

    fun onWebChannelOAuthLogin() {
        closePendingAuthTab()
    }

    private fun ensureRuntime(): FxaSyncRuntime {
        _runtime.value?.let { return it }
        synchronized(runtimeLock) {
            _runtime.value?.let { return it }
            return buildRuntime().also { _runtime.value = it }
        }
    }

    private suspend fun ensureStartedRuntime(): FxaSyncRuntime {
        foregroundStarted.set(true)
        configureSyncableStores()
        val rt = ensureRuntime()
        if (started.compareAndSet(false, true)) {
            startRuntime(rt, attachForeground = true)
        }
        return rt
    }

    private suspend fun rebuildRuntime() {
        configureSyncableStores()
        val oldRuntime = synchronized(runtimeLock) {
            val prev = _runtime.value
            prev?.let { detachRuntime(it) }
            val created = buildRuntime()
            _runtime.value = created
            prev to created
        }
        val (prev, created) = oldRuntime
        runCatching {
            prev?.stopSyncedTabsIfInitialized()
            prev?.accountManager?.close()
        }
        started.set(true)
        startRuntime(created, attachForeground = foregroundStarted.get())
    }

    private fun buildRuntime(): FxaSyncRuntime {
        val customServerUrl = preferencesStore.getCustomServerUrl()
        val serverConfig = HyperFoxFxaConfig.buildServerConfig(customServerUrl)
        val deviceConfig = HyperFoxFxaConfig.deviceConfig(preferencesStore.getDeviceName())
        val syncConfig = HyperFoxFxaConfig.syncConfig()
        val accountManager = FxaAccountManager(
            context = context,
            serverConfig = serverConfig,
            deviceConfig = deviceConfig,
            syncConfig = syncConfig,
            applicationScopes = setOf(SCOPE_SYNC),
            crashReporter = DiagnosticsCrashReporting,
        )
        val syncStore = SyncStore()
        val syncedTabsStorageProvider = lazy {
            SyncedTabsStorage(
                accountManager = accountManager,
                store = browserStore.get(),
                tabsStorage = remoteTabsStorage.get(),
                maxActiveTime = TimeUnit.DAYS.toMillis(14),
            )
        }
        val authFeature = FirefoxAccountsAuthFeature(
            accountManager = accountManager,
            redirectUrl = serverConfig.redirectUri,
        ) { _, authUrl ->
            scope.launch(Dispatchers.Main) {
                val tabId = tabsUseCases.get().addTab(url = authUrl, selectTab = true)
                activeAuthTabId.set(tabId)
                _navigateToBrowserEvents.tryEmit(Unit)
            }
        }
        accountManager.register(accountObserver)
        accountManager.syncStatusObserverRegistry.register(syncStatusObserver)
        return FxaSyncRuntime(
            serverConfig = serverConfig,
            accountManager = accountManager,
            syncStore = syncStore,
            syncedTabsStorageProvider = syncedTabsStorageProvider,
            authFeature = authFeature,
        )
    }

    private fun detachRuntime(runtime: FxaSyncRuntime) {
        runCatching { runtime.accountManager.unregister(accountObserver) }
        runCatching { runtime.accountManager.unregisterForSyncEvents(syncStatusObserver) }
    }

    private suspend fun startRuntime(runtime: FxaSyncRuntime, attachForeground: Boolean) {
        if (attachForeground) {
            withContext(Dispatchers.Main.immediate) {
                runCatching {
                    SyncStoreSupport(
                        store = runtime.syncStore,
                        fxaAccountManager = lazyOf(runtime.accountManager),
                        lifecycleOwner = ProcessLifecycleOwner.get(),
                        autoPause = false,
                    ).initialize()
                }.onFailure { error ->
                    Log.w(TAG, "Failed to initialize SyncStoreSupport", error)
                }
            }
        }
        runCatching {
            runtime.accountManager.start()
        }.onFailure { error ->
            Log.e(TAG, "Failed to start FxaAccountManager", error)
            _uiState.update {
                it.copy(errorMessage = error.localizedMessage ?: "Failed to initialize Firefox Sync")
            }
        }
        syncAccountSnapshot()
        if (attachForeground && runtime.accountManager.authenticatedAccount() != null) {
            runtime.syncedTabsStorage.start()
            refreshSyncedTabsInternal()
        }
    }

    private fun closePendingAuthTab() {
        val tabId = activeAuthTabId.getAndSet(null) ?: return
        scope.launch(Dispatchers.Main) {
            runCatching { tabsUseCases.get().removeTab(tabId) }
        }
    }

    private fun syncAccountSnapshot() {
        val rt = _runtime.value ?: return
        val account = rt.accountManager.authenticatedAccount()
        val profile = rt.accountManager.accountProfile()
        val remoteDeviceName = account?.deviceConstellation()?.state()?.currentDevice?.displayName
        val effectiveDeviceName = remoteDeviceName?.takeIf { it.isNotBlank() }
            ?: preferencesStore.getDeviceName()
            ?: HyperFoxFxaConfig.defaultDeviceName()
        if (!remoteDeviceName.isNullOrBlank()) {
            preferencesStore.setDeviceName(remoteDeviceName)
        }
        val profileEmail = profile?.email?.takeIf { it.isNotBlank() }
        _uiState.update { state ->
            state.copy(
                signedIn = account != null,
                needsReauth = rt.accountManager.accountNeedsReauth(),
                syncing = rt.accountManager.isSyncActive(),
                email = profileEmail ?: if (account == null) "" else state.email,
                displayName = profile?.displayName?.takeIf { it.isNotBlank() }
                    ?: profileEmail
                    ?: if (account == null) "" else state.displayName,
                avatarUrl = profile?.avatar?.url?.takeIf { it.isNotBlank() },
                deviceName = effectiveDeviceName,
                lastSyncedAtMs = preferencesStore.getLastSyncedAtMs(),
                enabledEngines = readEnabledEngines(),
                customServerUrl = preferencesStore.getCustomServerUrl(),
            )
        }
    }

    private suspend fun refreshSyncedTabsInternal() {
        val rt = _runtime.value ?: return
        if (rt.accountManager.authenticatedAccount() == null) {
            _uiState.update { it.copy(syncedDevices = emptyList()) }
            return
        }
        val devices = runCatching {
            rt.syncedTabsStorage.getSyncedDeviceTabs().map { it.toUiModel() }
        }.onFailure { error ->
            Log.w(TAG, "Failed to refresh synced tabs", error)
        }.getOrNull() ?: return
        _uiState.update { it.copy(syncedDevices = devices) }
    }

    private fun readEnabledEngines(): Set<SyncEngineType> {
        val status = runCatching { SyncEnginesStorage(context).getStatus() }.getOrDefault(emptyMap())
        return buildSet {
            if (status[SyncEngine.Bookmarks] != false) add(SyncEngineType.BOOKMARKS)
            if (status[SyncEngine.History] != false) add(SyncEngineType.HISTORY)
            if (status[SyncEngine.Tabs] != false) add(SyncEngineType.TABS)
            if (status[SyncEngine.Passwords] != false) add(SyncEngineType.PASSWORDS)
            if (status[SyncEngine.CreditCards] != false || status[SyncEngine.Addresses] != false) {
                add(SyncEngineType.AUTOFILL)
            }
        }
    }

    private companion object {
        const val TAG = "HyperFoxFxaSync"
        val DEFAULT_AUTH_SCOPES = setOf(SCOPE_SYNC, SCOPE_PROFILE, SCOPE_SESSION)
    }
}

private fun SyncEngineType.toMozillaEngines(): List<SyncEngine> = when (this) {
    SyncEngineType.BOOKMARKS -> listOf(SyncEngine.Bookmarks)
    SyncEngineType.HISTORY -> listOf(SyncEngine.History)
    SyncEngineType.TABS -> listOf(SyncEngine.Tabs)
    SyncEngineType.PASSWORDS -> listOf(SyncEngine.Passwords)
    SyncEngineType.AUTOFILL -> listOf(SyncEngine.CreditCards, SyncEngine.Addresses)
}

private fun SyncedDeviceTabs.toUiModel(): SyncedDeviceUi = SyncedDeviceUi(
    id = device.id,
    name = device.displayName,
    type = when (device.deviceType) {
        DeviceType.DESKTOP -> "desktop"
        DeviceType.TABLET -> "tablet"
        else -> "mobile"
    },
    tabs = tabs.mapNotNull { tab ->
        val entry = runCatching { tab.active() }.getOrNull() ?: return@mapNotNull null
        if (entry.url.isBlank()) return@mapNotNull null
        SyncedTabUi(
            title = entry.title.ifBlank { entry.url },
            url = entry.url,
            iconUrl = entry.iconUrl?.takeIf { it.isNotBlank() },
            lastUsedMs = tab.lastUsed,
        )
    },
)
