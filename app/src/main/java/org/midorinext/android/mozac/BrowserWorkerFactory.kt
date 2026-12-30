package org.midorinext.android.mozac

import android.content.Context
import android.os.Looper
import androidx.work.ListenableWorker
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import mozilla.components.feature.addons.AddonManager
import org.midorinext.android.MidoriApplication
import org.midorinext.android.storage.history.HyperFoxPlacesHistoryStorage
import org.midorinext.android.sync.FxaSyncManager

internal class BrowserWorkerFactory(
    private val application: MidoriApplication,
    private val addonManager: dagger.Lazy<AddonManager>,
    private val fxaSyncManager: dagger.Lazy<FxaSyncManager>,
    private val placesHistoryStorage: dagger.Lazy<HyperFoxPlacesHistoryStorage>,
) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters,
    ): ListenableWorker? {
        when (workerClassName) {
            ADDON_UPDATER_WORKER -> {
                fun prepare() {
                    application.initializeBrowser("addon_update_worker", restoreSession = false)
                    addonManager.get()
                }
                if (Looper.myLooper() == Looper.getMainLooper()) prepare()
                else runBlocking(Dispatchers.Main) { prepare() }
            }
            WORK_MANAGER_SYNC_WORKER,
            SYNCED_TABS_COMMANDS_FLUSH_WORKER -> {
                runBlocking(Dispatchers.IO) {
                    fxaSyncManager.get().ensureReadyForBackgroundWorker()
                }
            }
            PLACES_HISTORY_STORAGE_WORKER -> {
                placesHistoryStorage.get()
                runBlocking(Dispatchers.IO) {
                    fxaSyncManager.get().configureSyncableStores()
                }
            }
        }
        return null
    }

    private companion object {
        const val ADDON_UPDATER_WORKER = "mozilla.components.feature.addons.update.AddonUpdaterWorker"
        const val WORK_MANAGER_SYNC_WORKER = "mozilla.components.service.fxa.sync.WorkManagerSyncWorker"
        const val SYNCED_TABS_COMMANDS_FLUSH_WORKER = "mozilla.components.feature.syncedtabs.commands.SyncedTabsCommandsFlushWorker"
        const val PLACES_HISTORY_STORAGE_WORKER = "mozilla.components.browser.storage.sync.PlacesHistoryStorageWorker"
    }
}
