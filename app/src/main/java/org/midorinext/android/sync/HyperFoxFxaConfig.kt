package org.midorinext.android.sync

import android.content.Context
import android.os.Build
import mozilla.appservices.fxaclient.FxaConfig
import mozilla.appservices.fxaclient.FxaServer
import mozilla.components.concept.sync.DeviceCapability
import mozilla.components.concept.sync.DeviceConfig
import mozilla.components.concept.sync.DeviceType
import mozilla.components.concept.sync.FxAEntryPoint
import mozilla.components.concept.sync.PeriodicSyncConfig
import mozilla.components.concept.sync.SyncConfig
import mozilla.components.concept.sync.SyncEngine
import java.net.URI

enum class HyperFoxFxaEntryPoint(override val entryName: String) : FxAEntryPoint {
    SettingsMenu("hyperfox_settings_menu"),
    QrPairing("hyperfox_qr_pairing"),
    SyncedTabs("hyperfox_synced_tabs"),
}

interface FxaPreferencesStore {
    fun getCustomServerUrl(): String
    fun setCustomServerUrl(url: String)
    fun getDeviceName(): String?
    fun setDeviceName(name: String)
    fun getLastSyncedAtMs(): Long
    fun setLastSyncedAtMs(timestampMs: Long)
}

class SharedPrefsFxaPreferencesStore(context: Context) : FxaPreferencesStore {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun getCustomServerUrl(): String =
        prefs.getString(KEY_CUSTOM_SERVER_URL, "").orEmpty()

    override fun setCustomServerUrl(url: String) {
        prefs.edit().putString(KEY_CUSTOM_SERVER_URL, url).apply()
    }

    override fun getDeviceName(): String? =
        prefs.getString(KEY_DEVICE_NAME, null)?.takeIf { it.isNotBlank() }

    override fun setDeviceName(name: String) {
        prefs.edit().putString(KEY_DEVICE_NAME, name).apply()
    }

    override fun getLastSyncedAtMs(): Long = prefs.getLong(KEY_LAST_SYNCED_AT_MS, 0L)

    override fun setLastSyncedAtMs(timestampMs: Long) {
        prefs.edit().putLong(KEY_LAST_SYNCED_AT_MS, timestampMs).apply()
    }

    private companion object {
        const val PREFS_NAME = "hyperfox_fxa_sync"
        const val KEY_CUSTOM_SERVER_URL = "custom_server_url"
        const val KEY_DEVICE_NAME = "device_name"
        const val KEY_LAST_SYNCED_AT_MS = "last_synced_at_ms"
    }
}

object HyperFoxFxaConfig {
    const val CLIENT_ID = "a2270f727f45f648"
    const val REDIRECT_URL_WEBCHANNEL = "urn:ietf:wg:oauth:2.0:oob:oauth-redirect-webchannel"
    const val REDIRECT_URL_OAUTH = "https://accounts.firefox.com/oauth/success/a2270f727f45f648"
    const val DEFAULT_FXA_HOST = "accounts.firefox.com"
    const val PAIRING_PATH_PREFIX = "/pair"
    const val PAIRING_PATH_MARKER = "/pair/supp#"

    val SUPPORTED_SYNC_ENGINES: Set<SyncEngine> = setOf(
        SyncEngine.History,
        SyncEngine.Bookmarks,
        SyncEngine.Passwords,
        SyncEngine.Tabs,
        SyncEngine.CreditCards,
        SyncEngine.Addresses,
    )

    fun defaultDeviceName(): String {
        val model = Build.MODEL?.takeIf { it.isNotBlank() } ?: "Android"
        return "HyperFox on $model"
    }

    fun normalizeServerUrl(raw: String?): String {
        val trimmed = raw?.trim().orEmpty()
        if (trimmed.isEmpty()) return ""
        return trimmed.trimEnd('/')
    }

    fun isTokenServerUrl(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("/token/") || lower.contains("/1.0/sync/")
    }

    fun buildServerConfig(
        customServerUrl: String? = null,
        redirectUrl: String = REDIRECT_URL_WEBCHANNEL,
        tokenServerUrlOverride: String? = null,
    ): FxaConfig {
        val normalizedCustom = normalizeServerUrl(customServerUrl)
        val explicitTokenOverride = normalizeServerUrl(tokenServerUrlOverride).ifEmpty { null }
        if (explicitTokenOverride != null) {
            val server = if (normalizedCustom.isNotEmpty() && !isTokenServerUrl(normalizedCustom)) {
                FxaServer.Custom(normalizedCustom)
            } else {
                FxaServer.Release
            }
            return FxaConfig(
                server = server,
                clientId = CLIENT_ID,
                redirectUri = redirectUrl,
                tokenServerUrlOverride = explicitTokenOverride,
            )
        }
        return when {
            normalizedCustom.isEmpty() -> FxaConfig(
                server = FxaServer.Release,
                clientId = CLIENT_ID,
                redirectUri = redirectUrl,
                tokenServerUrlOverride = null,
            )
            isTokenServerUrl(normalizedCustom) -> FxaConfig(
                server = FxaServer.Release,
                clientId = CLIENT_ID,
                redirectUri = redirectUrl,
                tokenServerUrlOverride = normalizedCustom,
            )
            else -> FxaConfig(
                server = FxaServer.Custom(normalizedCustom),
                clientId = CLIENT_ID,
                redirectUri = redirectUrl,
                tokenServerUrlOverride = null,
            )
        }
    }

    fun deviceConfig(deviceName: String? = null): DeviceConfig = DeviceConfig(
        name = deviceName?.trim()?.takeIf { it.isNotEmpty() } ?: defaultDeviceName(),
        type = DeviceType.MOBILE,
        capabilities = setOf(DeviceCapability.SEND_TAB, DeviceCapability.CLOSE_TABS),
    )

    fun syncConfig(): SyncConfig = SyncConfig(
        supportedEngines = SUPPORTED_SYNC_ENGINES,
        periodicSyncConfig = PeriodicSyncConfig(periodMinutes = 240, initialDelayMinutes = 5),
    )

    fun isValidPairingUrl(url: String, customServerUrl: String? = null): Boolean {
        val trimmed = url.trim()
        val parsed = runCatching { URI(trimmed) }.getOrNull() ?: return false
        if (!"https".equals(parsed.scheme, ignoreCase = true)) return false
        val host = parsed.host?.lowercase() ?: return false
        val allowedHosts = buildSet {
            add(DEFAULT_FXA_HOST)
            add("accounts.stage.mozaws.net")
            add("accounts.firefox.com.cn")
            val normalizedCustom = normalizeServerUrl(customServerUrl)
            if (normalizedCustom.isNotEmpty() && !isTokenServerUrl(normalizedCustom)) {
                runCatching { URI(normalizedCustom).host?.lowercase() }.getOrNull()?.let { add(it) }
            }
        }
        if (host !in allowedHosts) return false

        val normalizedPath = parsed.path.orEmpty().trimEnd('/')
        val validPath = normalizedPath == PAIRING_PATH_PREFIX ||
            normalizedPath.startsWith("$PAIRING_PATH_PREFIX/")
        if (!validPath) return false

        val fragment = parsed.rawFragment.orEmpty()
        if (fragment.isBlank()) return false
        return fragment.contains("channel_id=") && fragment.contains("channel_key=")
    }

    fun isProtectedFxaUrl(url: String, customServerUrl: String? = null): Boolean {
        val trimmed = url.trim()
        if (trimmed.startsWith(REDIRECT_URL_WEBCHANNEL) || trimmed.startsWith(REDIRECT_URL_OAUTH)) {
            return true
        }
        val host = runCatching { URI(trimmed).host?.lowercase() }.getOrNull() ?: return false
        if (host == DEFAULT_FXA_HOST || host == "accounts.firefox.com.cn" || host == "accounts.stage.mozaws.net") {
            return true
        }
        val normalizedCustom = normalizeServerUrl(customServerUrl)
        if (normalizedCustom.isNotEmpty() && !isTokenServerUrl(normalizedCustom)) {
            val customHost = runCatching { URI(normalizedCustom).host?.lowercase() }.getOrNull()
            if (customHost != null && host == customHost) return true
        }
        return false
    }
}
