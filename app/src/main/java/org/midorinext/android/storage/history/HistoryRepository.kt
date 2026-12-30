package org.midorinext.android.storage.history

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import mozilla.components.concept.storage.HistoryStorage
import mozilla.components.concept.storage.PageObservation
import mozilla.components.concept.storage.PageVisit
import mozilla.components.concept.storage.SearchResult
import mozilla.components.concept.storage.VisitType
import org.midorinext.android.newtab.recentHomeSiteKey
import org.midorinext.android.suggest.Suggestion
import org.midorinext.android.suggest.SuggestionProvider
import javax.inject.Inject
import javax.inject.Singleton

data class RecentSite(
    val uri: String,
    val title: String? = null,
    val previewImageUrl: String? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class HistoryRepository internal constructor(
    private val storage: HistoryStorage,
) : HistoryStorage by storage, SuggestionProvider {

    @Inject
    constructor(
        placesHistoryStorage: HyperFoxPlacesHistoryStorage,
    ) : this(placesHistoryStorage as HistoryStorage)

    private val mutationVersion = MutableStateFlow(0L)
    val mutations: StateFlow<Long> = mutationVersion.asStateFlow()

    fun notifyChanged() {
        mutationVersion.update { it + 1L }
    }

    val hasHistoryFlow: Flow<Boolean> = mutationVersion
        .mapLatest {
            storage.getVisitsPaginated(offset = 0L, count = 1L, excludeTypes = emptyList()).isNotEmpty()
        }
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)

    val recentSitesFlow: Flow<List<RecentSite>> = mutationVersion
        .mapLatest { getRecentSites() }
        .distinctUntilChanged()
        .flowOn(Dispatchers.IO)

    private suspend fun getRecentSites(): List<RecentSite> {
        val visits = storage.getVisitsPaginated(
            offset = 0L,
            count = RECENT_FETCH_COUNT,
            excludeTypes = RECENT_EXCLUDED_TYPES,
        )
        val sites = linkedMapOf<String, RecentSite>()
        for (visit in visits) {
            if (sites.size >= RECENT_SITES_LIMIT) break
            val key = recentHomeSiteKey(visit.url) ?: continue
            if (key !in sites) {
                sites[key] = RecentSite(
                    uri = visit.url,
                    title = visit.title,
                    previewImageUrl = visit.previewImageUrl,
                )
            }
        }
        return sites.values.toList()
    }

    override suspend fun recordVisit(uri: String, visit: PageVisit) = withContext(Dispatchers.IO) {
        storage.recordVisit(uri, visit)
        notifyChanged()
    }

    suspend fun recordVisitWithTimestamp(uri: String, visit: PageVisit, timestamp: Long) = withContext(Dispatchers.IO) {
        if (System.currentTimeMillis() - timestamp < TIME_LIMIT) {
            storage.recordVisit(uri, visit)
            notifyChanged()
        }
    }

    override suspend fun recordObservation(uri: String, observation: PageObservation) = withContext(Dispatchers.IO) {
        storage.recordObservation(uri, observation)
        notifyChanged()
    }

    override suspend fun deleteEverything() = withContext(Dispatchers.IO) {
        storage.deleteEverything()
        notifyChanged()
    }

    override suspend fun deleteVisit(url: String, timestamp: Long) = withContext(Dispatchers.IO) {
        storage.deleteVisit(url, timestamp)
        notifyChanged()
    }

    override suspend fun deleteVisitsBetween(startTime: Long, endTime: Long) = withContext(Dispatchers.IO) {
        storage.deleteVisitsBetween(startTime, endTime)
        notifyChanged()
    }

    override suspend fun deleteVisitsFor(url: String) = withContext(Dispatchers.IO) {
        storage.deleteVisitsFor(url)
        notifyChanged()
    }

    override suspend fun deleteVisitsSince(since: Long) = withContext(Dispatchers.IO) {
        storage.deleteVisitsSince(since)
        notifyChanged()
    }

    override suspend fun runMaintenance(dbSizeLimit: UInt) = withContext(Dispatchers.IO) {
        storage.runMaintenance(dbSizeLimit)
        notifyChanged()
    }

    override fun getSuggestions(query: String, limit: Int): List<SearchResult> {
        if (query.isBlank() || limit <= 0) return emptyList()
        return storage.getSuggestions(query, limit)
    }

    override suspend fun getSuggestions(text: String): List<Suggestion> = withContext(Dispatchers.IO) {
        if (text.isBlank()) return@withContext emptyList()
        storage.getSuggestions(query = text, limit = 2).map { result ->
            Suggestion.OpenTabSuggestion(
                provider = this@HistoryRepository,
                search = text,
                title = result.title,
                url = result.url,
            )
        }
    }

    companion object {
        const val TIME_LIMIT = 1000L * 60 * 60 * 24 * 180 // 180 days ~ 6 months
        private const val RECENT_SITES_LIMIT = 3
        private const val RECENT_FETCH_COUNT = 40L
        private val RECENT_EXCLUDED_TYPES = listOf(
            VisitType.REDIRECT_PERMANENT,
            VisitType.REDIRECT_TEMPORARY,
            VisitType.DOWNLOAD,
        )
    }
}
