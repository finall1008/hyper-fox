package org.midorinext.android.adblock

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.net.URI
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

enum class BlockingLevel { OFF, TRACKERS, TRACKERS_AND_ADS }

data class BlockingSource(
    val url: String,
    val tracker: Boolean,
    val enabled: Boolean,
    val updatedAt: Long,
)

data class AdBlockConfiguration(
    val level: BlockingLevel = BlockingLevel.TRACKERS_AND_ADS,
    val strict: Boolean = false,
    val builtInTrackers: Boolean = true,
    val builtInAds: Boolean = true,
    val siteLevels: Map<String, BlockingLevel> = emptyMap(),
    val sources: List<BlockingSource> = emptyList(),
    val officialEnabled: Set<String> = emptySet(),
    val officialUpdatedAt: Map<String, Long> = emptyMap(),
    val rejectCookieBanners: Boolean = true,
) {
    fun levelFor(url: String): BlockingLevel = hostOf(url)?.let(siteLevels::get) ?: level

    internal fun hasBlockingSites(): Boolean = level != BlockingLevel.OFF || siteLevels.values.any { it != BlockingLevel.OFF }

    internal fun hasAdBlockingSites(): Boolean = level == BlockingLevel.TRACKERS_AND_ADS ||
        BlockingLevel.TRACKERS_AND_ADS in siteLevels.values
}

internal fun hostOf(url: String): String? = runCatching {
    URI(url).host?.lowercase(Locale.ROOT)?.takeIf { it.contains('.') }
}.getOrNull()

@Singleton
class AdBlockSettings @Inject constructor(@ApplicationContext private val context: Context) {
    private val preferences = context.getSharedPreferences("native_adblock", Context.MODE_PRIVATE)
    private val mutable = MutableStateFlow(read())
    val state = mutable.asStateFlow()
    val current: AdBlockConfiguration get() = mutable.value

    @Synchronized
    fun setLevel(level: BlockingLevel) = update { it.copy(level = level) }

    @Synchronized
    fun setStrict(enabled: Boolean) = update { it.copy(strict = enabled) }

    @Synchronized
    fun setBuiltInTrackers(enabled: Boolean) = update { it.copy(builtInTrackers = enabled) }

    @Synchronized
    fun setSiteLevel(host: String, level: BlockingLevel?) {
        val normalized = hostOf("https://$host") ?: return
        update {
            it.copy(
                siteLevels = it.siteLevels.toMutableMap().apply {
                    if (level == null) remove(normalized) else put(normalized, level)
                }
            )
        }
    }

    private fun update(transform: (AdBlockConfiguration) -> AdBlockConfiguration) {
        val next = transform(mutable.value)
        preferences.edit()
            .putString("level", next.level.name)
            .putBoolean("strict", next.strict)
            .putBoolean("built_in_trackers", next.builtInTrackers)
            .putStringSet("site_levels", next.siteLevels.map { "${it.key}|${it.value.name}" }.toSet())
            .apply()
        mutable.value = next
    }

    private fun read(): AdBlockConfiguration {
        val level = preferences.getString("level", null).toLevel() ?: BlockingLevel.TRACKERS_AND_ADS
        val sites = preferences.getStringSet("site_levels", emptySet()).orEmpty().mapNotNull { entry ->
            val parts = entry.split('|', limit = 2)
            parts.getOrNull(1).toLevel()?.let { parts[0] to it }
        }.toMap()
        return AdBlockConfiguration(
            level = level,
            strict = preferences.getBoolean("strict", false),
            builtInTrackers = preferences.getBoolean("built_in_trackers", true),
            siteLevels = sites,
        )
    }

    private fun String?.toLevel(): BlockingLevel? =
        runCatching { this?.let(BlockingLevel::valueOf) }.getOrNull()
}
