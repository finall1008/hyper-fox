package org.midorinext.android.ui.extensions

import android.content.Intent
import android.net.Uri
import android.text.Html
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aritxonly.teak.common.chrome.TeakLoadingIndicator
import com.aritxonly.teak.common.chrome.TeakLoadingRow
import com.aritxonly.teak.common.chrome.TeakTopGlassButton
import com.aritxonly.teak.common.settings.TeakSettingsCard
import com.aritxonly.teak.common.settings.TeakSettingsSwitchRow
import kotlinx.coroutines.delay
import mozilla.components.feature.addons.Addon
import mozilla.components.feature.addons.ui.translateName
import mozilla.components.feature.addons.ui.translateSummary
import org.midorinext.android.R
import org.midorinext.android.ui.theme.HyperDanger
import org.midorinext.android.ui.theme.HyperSuccess
import org.midorinext.android.ui.widgets.EmptyPagePlaceholder
import org.midorinext.android.ui.widgets.HyperCard
import org.midorinext.android.ui.widgets.HyperListPage
import org.midorinext.android.ui.widgets.HyperPrimaryButton
import org.midorinext.android.ui.widgets.HyperSearchInput
import org.midorinext.android.ui.widgets.HyperSecondaryButton
import org.midorinext.android.ui.widgets.HyperSectionLabel
import org.midorinext.android.ui.widgets.HyperTagPill
import org.midorinext.android.ui.widgets.rememberHyperBackAction
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val LocalXpiMimeTypes = arrayOf(
    "application/x-xpinstall",
    "application/zip",
    "application/octet-stream",
)

@Composable
fun ExtensionListScreen(
    onClose: () -> Unit,
    onAddonClick: (String) -> Unit = {},
    viewModel: ExtensionViewModel = hiltViewModel(),
) {
    val addons by viewModel.addons.collectAsStateWithLifecycle()
    val addonsLoading by viewModel.addonsLoading.collectAsStateWithLifecycle()
    val addonsError by viewModel.addonsError.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val installSuccess by viewModel.installSuccess.collectAsStateWithLifecycle()
    val installingAddonId by viewModel.installingAddonId.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val searchLoading by viewModel.searchLoading.collectAsStateWithLifecycle()
    val searchError by viewModel.searchError.collectAsStateWithLifecycle()

    val lazyListState = rememberLazyListState()
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val backAction = rememberHyperBackAction()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var includeDesktopCompatible by rememberSaveable { mutableStateOf(false) }

    val xpiPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.installFromLocalUri(context, uri)
        }
    }

    val installSuccessText = stringResource(R.string.hyperfox_ext_install_success)
    LaunchedEffect(installSuccess) {
        if (installSuccess) {
            Toast.makeText(context, installSuccessText, Toast.LENGTH_SHORT).show()
            viewModel.clearInstallSuccess()
        }
    }

    LaunchedEffect(searchQuery, includeDesktopCompatible) {
        val trimmed = searchQuery.trim()
        if (trimmed.isEmpty()) {
            viewModel.clearSearch()
        } else {
            delay(300L)
            viewModel.searchAddons(trimmed, includeDesktopCompatible)
        }
    }

    val installedAddons = remember(addons) { addons.filter { it.isInstalled() } }
    val recommendedAddons = remember(addons) { addons.filter { !it.isInstalled() } }
    val isSearching = searchQuery.trim().isNotEmpty()
    val localInstalledMatches = remember(installedAddons, searchQuery, context) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            emptyList()
        } else {
            installedAddons.filter { addon ->
                addon.translateName(context).contains(q, ignoreCase = true) ||
                    stripHtml(addon.translateSummary(context)).contains(q, ignoreCase = true)
            }
        }
    }
    val errorText = error?.let { stringResource(it.messageRes) }

    HyperListPage(
        title = stringResource(R.string.extensions_title),
        subtitle = if (installedAddons.isNotEmpty()) {
            "${stringResource(R.string.extensions_installed)} · ${installedAddons.size}"
        } else {
            null
        },
        onBack = backAction,
        listState = lazyListState,
        verticalSpacing = 10.dp,
        modifier = Modifier.testTag("extension_list"),
        actions = {
            TeakTopGlassButton(
                onClick = { xpiPickerLauncher.launch(LocalXpiMimeTypes) },
            ) {
                Icon(
                    painter = painterResource(R.drawable.icons_folder_add),
                    contentDescription = stringResource(R.string.hyperfox_ext_install_local_xpi),
                    tint = colors.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
        },
    ) {
        if (isLoading) {
            item(key = "local_installing") {
                HyperCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TeakLoadingIndicator(size = 20.dp)
                        Text(
                            text = stringResource(R.string.hyperfox_ext_installing_local),
                            fontSize = 14.5.sp,
                            color = colors.onSurface,
                        )
                    }
                }
            }
        }

        if (errorText != null) {
            item(key = "ext_error_banner") {
                HyperCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = errorText,
                            fontSize = 13.5.sp,
                            color = HyperDanger,
                            modifier = Modifier.weight(1f),
                        )
                        HyperSecondaryButton(
                            text = stringResource(R.string.ok),
                            onClick = { viewModel.clearError() },
                        )
                    }
                }
            }
        }

        item(key = "ext_search_controls") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HyperSearchInput(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    onSearch = {
                        val trimmed = searchQuery.trim()
                        if (trimmed.isNotEmpty()) {
                            viewModel.searchAddons(trimmed, includeDesktopCompatible)
                        }
                    },
                    placeholder = stringResource(R.string.hyperfox_ext_search_placeholder),
                    modifier = Modifier.testTag("extension_search"),
                )
                TeakSettingsCard {
                    TeakSettingsSwitchRow(
                        title = stringResource(R.string.hyperfox_ext_include_desktop),
                        description = stringResource(R.string.hyperfox_ext_include_desktop_desc),
                        checked = includeDesktopCompatible,
                        onCheckedChange = { includeDesktopCompatible = it },
                    )
                }
            }
        }

        if (isSearching) {
            if (localInstalledMatches.isNotEmpty()) {
                item(key = "search_installed_header") {
                    HyperSectionLabel(
                        text = stringResource(R.string.extensions_installed),
                        trailing = "${localInstalledMatches.size}",
                    )
                }
                items(localInstalledMatches, key = { "search_installed_${it.id}" }) { addon ->
                    AddonCardRow(
                        addon = addon,
                        isInstalling = installingAddonId == addon.id,
                        onClick = { onAddonClick(addon.id) },
                    )
                }
            }

            item(key = "search_remote_header") {
                HyperSectionLabel(
                    text = stringResource(R.string.hyperfox_ext_search_results),
                    trailing = if (!searchLoading && searchResults.isNotEmpty()) "${searchResults.size}" else null,
                )
            }

            when {
                searchLoading -> {
                    item(key = "search_loading") {
                        TeakLoadingRow(label = stringResource(R.string.hyperfox_ext_searching))
                    }
                }
                searchError != null -> {
                    item(key = "search_error") {
                        HyperCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = stringResource(R.string.hyperfox_ext_search_error, searchError.orEmpty()),
                                    fontSize = 14.sp,
                                    color = HyperDanger,
                                )
                                HyperPrimaryButton(
                                    text = stringResource(R.string.extensions_retry),
                                    onClick = {
                                        viewModel.searchAddons(searchQuery.trim(), includeDesktopCompatible)
                                    },
                                )
                            }
                        }
                    }
                }
                searchResults.isEmpty() -> {
                    item(key = "search_empty") {
                        EmptyPagePlaceholder(
                            icon = R.drawable.icons_search,
                            title = stringResource(R.string.extensions_search_empty),
                            subtitle = stringResource(R.string.hyperfox_ext_include_desktop_desc),
                        )
                    }
                }
                else -> {
                    val installedIds = installedAddons.mapTo(hashSetOf()) { it.id }
                    items(searchResults, key = { "amo_${it.id}" }) { addon ->
                        AddonCardRow(
                            addon = addon,
                            isInstalling = installingAddonId == addon.id,
                            forceInstalledBadge = addon.id in installedIds,
                            onClick = { onAddonClick(addon.id) },
                        )
                    }
                }
            }
        } else {
            when {
                addonsLoading && addons.isEmpty() -> {
                    item(key = "addons_loading") {
                        Box(modifier = Modifier.testTag("extension_list_loading")) {
                            TeakLoadingRow(label = stringResource(R.string.extensions_loading))
                        }
                    }
                }
                addonsError != null && addons.isEmpty() -> {
                    item(key = "addons_load_error") {
                        HyperCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.icons_extension),
                                    contentDescription = null,
                                    tint = colors.onBackgroundVariant,
                                    modifier = Modifier.size(44.dp),
                                )
                                Text(
                                    text = stringResource(R.string.extensions_load_error),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                )
                                HyperPrimaryButton(
                                    text = stringResource(R.string.extensions_retry),
                                    onClick = { viewModel.loadAddons(allowCache = false) },
                                )
                            }
                        }
                    }
                }
                else -> {
                    if (addonsLoading) {
                        item(key = "addons_refreshing") {
                            TeakLoadingRow(verticalPadding = 12.dp, label = null)
                        }
                    }

                    if (installedAddons.isNotEmpty()) {
                        item(key = "header_installed") {
                            HyperSectionLabel(
                                text = stringResource(R.string.extensions_installed),
                                trailing = "${installedAddons.size}",
                            )
                        }
                        items(installedAddons, key = { "installed_${it.id}" }) { addon ->
                            AddonCardRow(
                                addon = addon,
                                isInstalling = installingAddonId == addon.id,
                                onClick = { onAddonClick(addon.id) },
                            )
                        }
                    }

                    if (recommendedAddons.isNotEmpty()) {
                        item(key = "header_recommended") {
                            HyperSectionLabel(
                                text = stringResource(R.string.extensions_recommended),
                                trailing = "${recommendedAddons.size}",
                            )
                        }
                        items(recommendedAddons, key = { "recommended_${it.id}" }) { addon ->
                            AddonCardRow(
                                addon = addon,
                                isInstalling = installingAddonId == addon.id,
                                onClick = { onAddonClick(addon.id) },
                            )
                        }
                    }
                }
            }

            item(key = "ext_bottom_actions") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HyperSecondaryButton(
                        text = stringResource(R.string.hyperfox_ext_install_local_xpi),
                        leadingIcon = R.drawable.icons_folder_add,
                        onClick = { xpiPickerLauncher.launch(LocalXpiMimeTypes) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    HyperSecondaryButton(
                        text = stringResource(R.string.extensions_more),
                        leadingIcon = R.drawable.icons_open,
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://addons.mozilla.org/en-US/android/"))
                            context.startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun AddonCardRow(
    addon: Addon,
    isInstalling: Boolean,
    forceInstalledBadge: Boolean = false,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val name = addon.translateName(context)
    val summary = stripHtml(addon.translateSummary(context))
    val installed = addon.isInstalled() || forceInstalledBadge

    HyperCard(
        modifier = Modifier.testTag("extension_addon:${addon.id}"),
        onClick = if (!isInstalling) onClick else null,
        insideMargin = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AddonIcon(
                iconUrl = addon.iconUrl,
                installedIcon = addon.provideIcon(),
                modifier = Modifier.size(46.dp),
                cornerRadius = 12.dp,
                fallbackIconSize = 26.dp,
            )

            Spacer(Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = name,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (summary.isNotBlank()) {
                    Text(
                        text = summary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = colors.onBackgroundVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val rating = addon.rating
                if (rating != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        RatingStars(rating = rating.average)
                        Text(
                            text = "(${rating.reviews})",
                            fontSize = 11.5.sp,
                            color = colors.onBackgroundVariant,
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            if (isInstalling) {
                TeakLoadingIndicator(size = 20.dp)
            } else if (installed) {
                HyperTagPill(
                    text = stringResource(R.string.extensions_installed_label),
                    tint = HyperSuccess,
                )
            }
        }
    }
}

@Composable
fun RatingStars(rating: Float, modifier: Modifier = Modifier) {
    val colors = MiuixTheme.colorScheme
    Row(modifier = modifier) {
        val fullStars = rating.toInt()
        val hasHalf = (rating - fullStars) >= 0.5f
        repeat(5) { index ->
            val tint = when {
                index < fullStars -> colors.primary
                index == fullStars && hasHalf -> colors.primary.copy(alpha = 0.5f)
                else -> colors.onBackgroundVariant.copy(alpha = 0.3f)
            }
            Text(
                text = "★",
                color = tint,
                fontSize = 12.sp,
            )
        }
    }
}

/** Strip HTML tags from a string, converting entities and tags to plain text. */
internal fun stripHtml(html: String): String {
    if (html.isBlank()) return html
    return Html.fromHtml(html, Html.FROM_HTML_MODE_COMPACT)
        .toString()
        .trim()
}
