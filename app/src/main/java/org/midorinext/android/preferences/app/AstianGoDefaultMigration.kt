package org.midorinext.android.preferences.app

import androidx.datastore.core.DataMigration

object AstianGoDefaultMigration : DataMigration<AppPreferences> {
    override suspend fun shouldMigrate(currentData: AppPreferences): Boolean =
        !currentData.astiangoDefaultMigrationCompleted ||
            currentData.searchEngine == SearchEnginePreference.ASTIANGO ||
            currentData.privateSearchEngine == SearchEnginePreference.ASTIANGO

    override suspend fun migrate(currentData: AppPreferences): AppPreferences =
        currentData.toBuilder().apply {
            if (searchEngine == SearchEnginePreference.ASTIANGO) {
                searchEngine = SearchEnginePreference.GOOGLE
            }
            if (privateSearchEngine == SearchEnginePreference.ASTIANGO) {
                privateSearchEngine = SearchEnginePreference.GOOGLE
            }
            astiangoDefaultMigrationCompleted = true
        }.build()

    override suspend fun cleanUp() = Unit
}
