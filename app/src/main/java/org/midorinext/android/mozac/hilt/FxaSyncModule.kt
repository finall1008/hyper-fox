package org.midorinext.android.mozac.hilt

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import mozilla.components.browser.storage.sync.RemoteTabsStorage
import org.midorinext.android.diagnostics.DiagnosticsCrashReporting
import org.midorinext.android.sync.FxaPreferencesStore
import org.midorinext.android.sync.SharedPrefsFxaPreferencesStore
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object FxaSyncModule {
    @Singleton
    @Provides
    fun provideFxaPreferencesStore(
        @ApplicationContext context: Context,
    ): FxaPreferencesStore = SharedPrefsFxaPreferencesStore(context)

    @Singleton
    @Provides
    fun provideRemoteTabsStorage(
        @ApplicationContext context: Context,
    ): RemoteTabsStorage = RemoteTabsStorage(
        context = context,
        crashReporter = DiagnosticsCrashReporting,
    )
}
