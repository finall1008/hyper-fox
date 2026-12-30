package org.midorinext.android.ui.extensions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aritxonly.teak.common.chrome.TeakChromeDefaults
import com.aritxonly.teak.common.chrome.TeakLargeTitle
import com.aritxonly.teak.common.chrome.TeakLoadingIndicator
import com.aritxonly.teak.common.chrome.TeakLoadingRow
import com.aritxonly.teak.common.chrome.TeakPageScaffold
import com.aritxonly.teak.common.chrome.TrackTeakPageScroll
import com.aritxonly.teak.common.chrome.rememberTeakPageScrollState
import com.aritxonly.teak.common.material.TeakGlassButton
import com.aritxonly.teak.common.modal.AlertDialog
import com.aritxonly.teak.common.modal.TextButton
import com.aritxonly.teak.common.settings.TeakSettingsActionRow
import com.aritxonly.teak.common.settings.TeakSettingsCard
import com.aritxonly.teak.common.settings.TeakSettingsSwitchRow
import mozilla.components.feature.addons.ui.translateDescription
import mozilla.components.feature.addons.ui.translateName
import mozilla.components.feature.addons.ui.translateSummary
import org.midorinext.android.R
import org.midorinext.android.ui.theme.HyperDanger
import org.midorinext.android.ui.theme.HyperSuccess
import org.midorinext.android.ui.widgets.HyperCard
import org.midorinext.android.ui.widgets.HyperSecondaryButton
import org.midorinext.android.ui.widgets.HyperTagPill
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Locale

@Composable
fun AddonDetailScreen(
    addonId: String,
    onClose: () -> Unit,
    viewModel: ExtensionViewModel,
    onOpenBrowser: () -> Unit = onClose,
) {
    val addons by viewModel.addons.collectAsStateWithLifecycle()
    val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
    val addon = remember(addons, searchResults, addonId) {
        addons.find { it.id == addonId } ?: searchResults.find { it.id == addonId }
    }
    val installingAddonId by viewModel.installingAddonId.collectAsStateWithLifecycle()
    val webExtensionStates by viewModel.webExtensionStates.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()

    val pageState = rememberTeakPageScrollState()
    val listState = rememberLazyListState()
    val colors = MiuixTheme.colorScheme
    val context = LocalContext.current

    if (addon == null) {
        TeakPageScaffold(
            title = stringResource(R.string.extensions_detail_title),
            onBack = onClose,
            pageState = pageState,
            modifier = Modifier.testTag("addon_detail"),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                TeakLoadingRow(label = stringResource(R.string.extensions_loading))
            }
        }
        return
    }

    val name = addon.translateName(context)
    val authorName = addon.author?.name?.takeIf { it.isNotBlank() }
    val summary = stripHtml(addon.translateSummary(context))
    val description = stripHtml(addon.translateDescription(context))
    val isInstalled = addon.isInstalled()
    val isInstalling = installingAddonId == addon.id
    var showUninstallDialog by remember { mutableStateOf(false) }
    val browserAction = remember(webExtensionStates, addon.id) {
        webExtensionStates[addon.id]?.browserAction
    }
    val errorText = error?.let { stringResource(it.messageRes) }
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    TeakPageScaffold(
        title = name,
        onBack = onClose,
        pageState = pageState,
        modifier = Modifier.testTag("addon_detail"),
        overlay = {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
            ) {
                if (isInstalled) {
                    TeakGlassButton(
                        onClick = { showUninstallDialog = true },
                        capsule = true,
                        prominent = false,
                        minHeight = 52.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.icons_trash),
                            contentDescription = null,
                            tint = HyperDanger,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.extensions_uninstall),
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = HyperDanger,
                        )
                    }
                } else {
                    TeakGlassButton(
                        onClick = { viewModel.installAddon(addon) },
                        enabled = !isInstalling,
                        capsule = true,
                        prominent = true,
                        minHeight = 52.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (isInstalling) {
                            TeakLoadingIndicator(size = 18.dp)
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.extensions_installing),
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onPrimary,
                            )
                        } else {
                            Icon(
                                painter = painterResource(R.drawable.icons_extension),
                                contentDescription = null,
                                tint = colors.onPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.extensions_install),
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onPrimary,
                            )
                        }
                    }
                }
            }
        },
    ) {
        TrackTeakPageScroll(listState, pageState)
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(
                top = statusTop + TeakChromeDefaults.ContentTopPadding,
                bottom = navBottom + 104.dp,
            ),
        ) {
            item(key = "addon_title") {
                TeakLargeTitle(
                    title = name,
                    subtitle = authorName?.let { stringResource(R.string.extensions_author_by, it) },
                    pageState = pageState,
                    modifier = Modifier.padding(horizontal = TeakChromeDefaults.ContentHorizontalPadding),
                )
            }

            if (errorText != null) {
                item(key = "addon_error") {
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

            item(key = "addon_hero") {
                HyperCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        AddonIcon(
                            iconUrl = addon.iconUrl,
                            installedIcon = addon.provideIcon(),
                            modifier = Modifier.size(60.dp),
                            cornerRadius = 16.dp,
                            fallbackIconSize = 34.dp,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = name,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (isInstalled) {
                                    HyperTagPill(
                                        text = stringResource(R.string.extensions_installed_label),
                                        tint = HyperSuccess,
                                    )
                                }
                                if (addon.version.isNotBlank()) {
                                    HyperTagPill(
                                        text = "v${addon.version}",
                                        tint = colors.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            val rating = addon.rating
            if (rating != null || addon.version.isNotBlank()) {
                item(key = "addon_stats") {
                    HyperCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (rating != null) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    RatingStars(rating = rating.average)
                                    Text(
                                        text = String.format(Locale.getDefault(), "%.1f", rating.average),
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = colors.onSurface,
                                    )
                                    Text(
                                        text = stringResource(R.string.extensions_ratings, rating.reviews.toString()),
                                        fontSize = 12.sp,
                                        color = colors.onBackgroundVariant,
                                    )
                                }
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = addon.version.ifBlank { "-" },
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colors.onSurface,
                                )
                                Text(
                                    text = stringResource(R.string.hyperfox_ext_version_label),
                                    fontSize = 12.sp,
                                    color = colors.onBackgroundVariant,
                                )
                            }
                        }
                    }
                }
            }

            if (summary.isNotBlank() || description.isNotBlank()) {
                item(key = "addon_desc") {
                    HyperCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (summary.isNotBlank()) {
                                Text(
                                    text = summary,
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.onSurface,
                                )
                            }
                            if (description.isNotBlank() && description != summary) {
                                Text(
                                    text = description,
                                    fontSize = 14.sp,
                                    lineHeight = 21.sp,
                                    color = colors.onBackgroundVariant,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "addon_permissions") {
                val permissions = addon.translatePermissions(context)
                HyperCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.extensions_permissions),
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                        if (permissions.isEmpty()) {
                            Text(
                                text = stringResource(R.string.extensions_no_permissions),
                                fontSize = 13.5.sp,
                                color = colors.onBackgroundVariant,
                            )
                        } else {
                            permissions.forEach { permission ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("•", fontSize = 13.5.sp, color = colors.primary)
                                    Text(
                                        text = permission,
                                        fontSize = 13.5.sp,
                                        lineHeight = 19.sp,
                                        color = colors.onBackgroundVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isInstalled) {
                item(key = "addon_controls") {
                    Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                        TeakSettingsCard {
                            TeakSettingsSwitchRow(
                                title = stringResource(R.string.extensions_enabled),
                                checked = addon.isEnabled(),
                                onCheckedChange = {
                                    viewModel.toggleEnabled(addon.id, addon.isEnabled())
                                },
                            )
                            if (browserAction != null) {
                                TeakSettingsActionRow(
                                    title = stringResource(R.string.extensions_open_popup),
                                    onClick = {
                                        onOpenBrowser()
                                        viewModel.triggerBrowserAction(addon.id, delayMs = 260L)
                                    },
                                )
                            }
                        }
                    }
                }
            }

            item(key = "addon_bottom_spacer") {
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (showUninstallDialog) {
        AlertDialog(
            show = true,
            onDismissRequest = { showUninstallDialog = false },
            miuixTitle = stringResource(R.string.extensions_uninstall),
            miuixSummary = stringResource(R.string.extensions_uninstall_confirm, name),
            confirmButton = {
                TextButton(
                    onClick = {
                        showUninstallDialog = false
                        viewModel.uninstall(addon.id)
                        onClose()
                    },
                    miuixText = stringResource(R.string.extensions_uninstall),
                    destructive = true,
                ) {}
            },
            dismissButton = {
                TextButton(
                    onClick = { showUninstallDialog = false },
                    miuixText = stringResource(android.R.string.cancel),
                ) {}
            },
        )
    }
}
