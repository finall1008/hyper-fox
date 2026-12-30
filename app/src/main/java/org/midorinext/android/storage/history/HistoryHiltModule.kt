package org.midorinext.android.storage.history

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import mozilla.components.browser.storage.sync.PlacesHistoryStorage
import mozilla.components.concept.storage.HistoryStorage
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object HistoryHiltModule {
    @Singleton
    @Provides
    fun provideHyperFoxPlacesHistoryStorage(
        @ApplicationContext context: Context,
    ): HyperFoxPlacesHistoryStorage = HyperFoxPlacesHistoryStorage(context)

    @Singleton
    @Provides
    fun providePlacesHistoryStorage(
        placesHistoryStorage: HyperFoxPlacesHistoryStorage,
    ): PlacesHistoryStorage = placesHistoryStorage

    @Singleton
    @Provides
    fun provideHistoryStorage(
        historyRepository: HistoryRepository,
    ): HistoryStorage = historyRepository
}
