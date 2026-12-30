package org.midorinext.android.ui.extensions

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import mozilla.components.browser.state.state.WebExtensionState
import mozilla.components.browser.state.store.BrowserStore
import mozilla.components.concept.engine.webextension.InstallationMethod
import mozilla.components.concept.engine.webextension.PermissionPromptResponse
import mozilla.components.concept.engine.webextension.WebExtensionInstallException
import mozilla.components.feature.addons.Addon
import mozilla.components.lib.state.ext.flow
import org.midorinext.android.R
import org.midorinext.android.extensions.ExtensionItem
import org.midorinext.android.extensions.ExtensionManager
import java.io.File
import java.io.IOException
import javax.inject.Inject

private const val TAG = "ExtensionViewModel"
private const val INSTALL_TIMEOUT_MS = 120_000L
private const val TECHNICAL_AND_INTERACTION_PERMISSION = "technicalAndInteraction"
private const val XPI_CACHE_DIR = "XPIs"

enum class ExtensionUiError(@StringRes val messageRes: Int) {
    LOAD(R.string.extensions_error_load_actionable),
    ACTION(R.string.extensions_error_action_actionable)
}

@HiltViewModel
class ExtensionViewModel @Inject constructor(
    private val extensionManager: ExtensionManager,
    private val store: BrowserStore,
    private val popupCoordinator: ExtensionPopupCoordinator,
) : ViewModel() {

    val webExtensionStates: StateFlow<Map<String, WebExtensionState>> = store.flow()
        .map { it.extensions }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val extensions: StateFlow<List<ExtensionItem>> = extensionManager.extensions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<ExtensionUiError?>(null)
    val error: StateFlow<ExtensionUiError?> = _error.asStateFlow()

    private val _installSuccess = MutableStateFlow(false)
    val installSuccess: StateFlow<Boolean> = _installSuccess.asStateFlow()

    private val _addons = MutableStateFlow<List<Addon>>(emptyList())
    val addons: StateFlow<List<Addon>> = _addons.asStateFlow()

    private val _addonsLoading = MutableStateFlow(true)
    val addonsLoading: StateFlow<Boolean> = _addonsLoading.asStateFlow()

    private val _addonsError = MutableStateFlow<ExtensionUiError?>(null)
    val addonsError: StateFlow<ExtensionUiError?> = _addonsError.asStateFlow()

    private val _installingAddonId = MutableStateFlow<String?>(null)
    val installingAddonId: StateFlow<String?> = _installingAddonId.asStateFlow()

    private val _searchResults = MutableStateFlow<List<Addon>>(emptyList())
    val searchResults: StateFlow<List<Addon>> = _searchResults.asStateFlow()

    private val _searchLoading = MutableStateFlow(false)
    val searchLoading: StateFlow<Boolean> = _searchLoading.asStateFlow()

    private val _searchError = MutableStateFlow<String?>(null)
    val searchError: StateFlow<String?> = _searchError.asStateFlow()

    private var searchJob: Job? = null

    init {
        loadAddons()
    }

    fun loadAddons(allowCache: Boolean = true) {
        viewModelScope.launch {
            _addonsLoading.value = true
            _addonsError.value = null
            try {
                _addons.value = extensionManager.getAddons(allowCache)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load add-ons", e)
                _addonsError.value = ExtensionUiError.LOAD
            } finally {
                _addonsLoading.value = false
            }
        }
    }

    fun installAddon(addon: Addon) {
        val url = addon.downloadUrl
        if (url.isBlank() || _installingAddonId.value != null) return
        viewModelScope.launch {
            _installingAddonId.value = addon.id
            _error.value = null
            _installSuccess.value = false

            try {
                withTimeout(INSTALL_TIMEOUT_MS) {
                    extensionManager.install(url)
                }
                _installSuccess.value = true
                // Refresh the list to update install states
                loadAddons(allowCache = false)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Timed out installing add-on ${addon.id}", e)
                _error.value = ExtensionUiError.ACTION
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (e !is WebExtensionInstallException.UserCancelled) {
                    Log.e(TAG, "Failed to install add-on", e)
                    _error.value = ExtensionUiError.ACTION
                }
            } finally {
                _installingAddonId.value = null
            }
        }
    }

    fun install(url: String) {
        if (url.isBlank()) return
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            _installSuccess.value = false
            try {
                withTimeout(INSTALL_TIMEOUT_MS) {
                    extensionManager.install(url.trim())
                }
                _installSuccess.value = true
                loadAddons(allowCache = false)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Timed out installing extension from URL", e)
                _error.value = ExtensionUiError.ACTION
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (e !is WebExtensionInstallException.UserCancelled) {
                    Log.e(TAG, "Failed to install extension from URL", e)
                    _error.value = ExtensionUiError.ACTION
                }
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun uninstall(extensionId: String) {
        viewModelScope.launch {
            _error.value = null
            try {
                extensionManager.uninstall(extensionId)
                loadAddons(allowCache = true)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to uninstall extension", e)
                _error.value = ExtensionUiError.ACTION
            }
        }
    }

    fun toggleEnabled(extensionId: String, currentlyEnabled: Boolean) {
        viewModelScope.launch {
            _error.value = null
            try {
                extensionManager.setEnabled(extensionId, !currentlyEnabled)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to toggle extension", e)
                _error.value = ExtensionUiError.ACTION
            }
        }
    }

    fun searchAddons(query: String, includeDesktopCompatible: Boolean = false) {
        val trimmed = query.trim()
        searchJob?.cancel()
        if (trimmed.isEmpty()) {
            _searchResults.value = emptyList()
            _searchLoading.value = false
            _searchError.value = null
            return
        }
        searchJob = viewModelScope.launch {
            _searchLoading.value = true
            _searchError.value = null
            try {
                _searchResults.value = extensionManager.searchAddons(
                    query = trimmed,
                    includeDesktopCompatible = includeDesktopCompatible,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to search add-ons for '$trimmed'", e)
                _searchError.value = e.localizedMessage ?: "Search failed"
            } finally {
                _searchLoading.value = false
            }
        }
    }

    fun clearSearch() {
        searchJob?.cancel()
        searchJob = null
        _searchResults.value = emptyList()
        _searchLoading.value = false
        _searchError.value = null
    }

    fun installFromLocalUri(context: Context, uri: Uri) {
        if (_isLoading.value) return
        val appContext = context.applicationContext
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            _installSuccess.value = false
            var tempFile: File? = null
            try {
                tempFile = withContext(Dispatchers.IO) {
                    val xpiDir = File(appContext.cacheDir, XPI_CACHE_DIR).apply { mkdirs() }
                    val dest = File(xpiDir, "local_${System.currentTimeMillis()}.xpi")
                    appContext.contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().use { output -> input.copyTo(output) }
                    } ?: throw IOException("Unable to open local XPI URI: $uri")
                    dest
                }
                val fileUri = Uri.fromFile(tempFile).toString()
                withTimeout(INSTALL_TIMEOUT_MS) {
                    extensionManager.install(fileUri, InstallationMethod.FROM_FILE)
                }
                _installSuccess.value = true
                loadAddons(allowCache = false)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Timed out installing local XPI", e)
                _error.value = ExtensionUiError.ACTION
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (e !is WebExtensionInstallException.UserCancelled) {
                    Log.e(TAG, "Failed to install local XPI from $uri", e)
                    _error.value = ExtensionUiError.ACTION
                }
            } finally {
                tempFile?.let { file ->
                    withContext(Dispatchers.IO) { runCatching { file.delete() } }
                }
                _isLoading.value = false
            }
        }
    }

    fun getAddonById(addonId: String): Addon? =
        _addons.value.find { it.id == addonId }
            ?: _searchResults.value.find { it.id == addonId }

    fun clearError() { _error.value = null }
    fun clearInstallSuccess() { _installSuccess.value = false }

    fun triggerBrowserAction(addonId: String, delayMs: Long = 0L) {
        popupCoordinator.requestPopup(addonId, delayMs = delayMs)
    }
}

/**
 * Approves an installation prompt. GeckoView throws [IllegalStateException] when the prompt result
 * was already completed, which happens when a stale prompt remains in the store or another
 * collector answered first. Returns whether this call was the one that completed the prompt.
 */
internal fun confirmInstallPermissions(
    dataCollectionPermissions: List<String>,
    onConfirm: (PermissionPromptResponse) -> Unit,
): Boolean = try {
    onConfirm(approvedPermissionResponse(dataCollectionPermissions))
    true
} catch (e: IllegalStateException) {
    Log.w(TAG, "Install prompt was already answered", e)
    false
}

internal fun approvedPermissionResponse(
    dataCollectionPermissions: List<String>,
) = PermissionPromptResponse(
    isPermissionsGranted = true,
    isPrivateModeGranted = false,
    isTechnicalAndInteractionDataGranted =
        TECHNICAL_AND_INTERACTION_PERMISSION in dataCollectionPermissions,
)
