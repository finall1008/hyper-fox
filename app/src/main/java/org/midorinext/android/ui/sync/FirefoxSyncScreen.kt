package org.midorinext.android.ui.sync

import android.text.format.DateUtils
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.aritxonly.teak.common.chrome.TeakChromeDefaults
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import com.aritxonly.teak.common.chrome.TeakLoadingIndicator
import com.aritxonly.teak.common.chrome.TeakPageScaffold
import com.aritxonly.teak.common.chrome.rememberTeakPageScrollState
import com.aritxonly.teak.common.modal.AlertDialog
import com.aritxonly.teak.common.modal.TextButton
import com.aritxonly.teak.common.settings.TeakSettingsActionRow
import com.aritxonly.teak.common.settings.TeakSettingsCard
import com.aritxonly.teak.common.settings.TeakSettingsPage
import com.aritxonly.teak.common.settings.TeakSettingsSwitchRow
import com.aritxonly.teak.common.settings.TeakSettingsValueRow
import org.midorinext.android.R
import org.midorinext.android.ui.theme.HyperDanger
import org.midorinext.android.ui.theme.HyperWarning
import org.midorinext.android.ui.widgets.HyperCard
import org.midorinext.android.ui.widgets.HyperPrimaryButton
import org.midorinext.android.ui.widgets.HyperSecondaryButton
import org.midorinext.android.ui.widgets.HyperTagPill
import org.midorinext.android.ui.widgets.MidoriIconOnBackground
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun FirefoxSyncScreen(
    onBack: () -> Unit,
    state: FirefoxSyncUiState = LocalFirefoxSyncUiState.current,
    actions: FirefoxSyncActions = LocalFirefoxSyncActions.current,
) {
    val pageState = rememberTeakPageScrollState()
    val colors = MiuixTheme.colorScheme
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var showRenameDialog by remember { mutableStateOf(false) }
    var showSignOutDialog by remember { mutableStateOf(false) }
    var customServerExpanded by rememberSaveable { mutableStateOf(state.customServerUrl.isNotBlank()) }
    var customServerDraft by remember(state.customServerUrl) { mutableStateOf(state.customServerUrl) }

    TeakPageScaffold(
        title = stringResource(R.string.hyperfox_sync_page_title),
        onBack = onBack,
        showBackButton = true,
        pageState = pageState,
    ) {
        TeakSettingsPage(
            title = stringResource(R.string.hyperfox_sync_page_title),
            subtitle = if (state.signedIn) {
                state.email.ifBlank { state.displayName.ifBlank { null } }
            } else {
                stringResource(R.string.hyperfox_sync_signed_out_summary)
            },
            pageState = pageState,
            contentPadding = PaddingValues(
                start = TeakChromeDefaults.ContentHorizontalPadding,
                end = TeakChromeDefaults.ContentHorizontalPadding,
                top = TeakChromeDefaults.ContentTopPadding,
                bottom = navBottom + TeakChromeDefaults.ContentBottomPadding,
            ),
        ) {
            if (!state.errorMessage.isNullOrBlank()) {
                item(key = "sync_error") {
                    Spacer(Modifier.height(8.dp))
                    HyperCard(horizontalMargin = 0.dp) {
                        Text(
                            text = state.errorMessage,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            color = HyperDanger,
                        )
                    }
                }
            }

            if (state.signedIn && state.needsReauth) {
                item(key = "sync_reauth") {
                    Spacer(Modifier.height(8.dp))
                    HyperCard(horizontalMargin = 0.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(R.string.hyperfox_sync_reauth_banner),
                                fontSize = 14.sp,
                                lineHeight = 20.sp,
                                color = HyperWarning,
                            )
                            HyperPrimaryButton(
                                text = stringResource(R.string.hyperfox_sync_reauth_action),
                                onClick = actions::signInWithWeb,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            if (!state.signedIn) {
                item(key = "sync_signed_out_hero") {
                    Spacer(Modifier.height(8.dp))
                    SignedOutHeroCard(
                        onSignInWeb = actions::signInWithWeb,
                        onPairQr = actions::pairWithQr,
                    )
                }

                item(key = "sync_custom_server") {
                    TeakSettingsCard(stringResource(R.string.hyperfox_sync_custom_server_title)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { customServerExpanded = !customServerExpanded }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.hyperfox_sync_custom_server_title),
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.onSurface,
                                )
                                Text(
                                    text = state.customServerUrl.ifBlank {
                                        stringResource(R.string.hyperfox_sync_custom_server_summary)
                                    },
                                    fontSize = 12.5.sp,
                                    color = colors.onBackgroundVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                painter = painterResource(
                                    if (customServerExpanded) R.drawable.icons_chevron_down_small else R.drawable.icons_chevron_forward,
                                ),
                                contentDescription = null,
                                tint = colors.onBackgroundVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        AnimatedVisibility(visible = customServerExpanded) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                HorizontalDivider()
                                TextField(
                                    value = customServerDraft,
                                    onValueChange = { customServerDraft = it },
                                    label = stringResource(R.string.hyperfox_sync_custom_server_hint),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    HyperPrimaryButton(
                                        text = stringResource(R.string.hyperfox_sync_custom_server_save),
                                        onClick = { actions.updateCustomServer(customServerDraft.trim()) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (state.customServerUrl.isNotBlank() || customServerDraft.isNotBlank()) {
                                        HyperSecondaryButton(
                                            text = stringResource(R.string.hyperfox_sync_custom_server_reset),
                                            onClick = {
                                                customServerDraft = ""
                                                actions.updateCustomServer("")
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item(key = "sync_profile_card") {
                    Spacer(Modifier.height(8.dp))
                    SignedInProfileCard(state = state)
                }

                item(key = "sync_account_card") {
                    val lastSyncedLabel = if (state.lastSyncedAtMs > 0L) {
                        DateUtils.getRelativeTimeSpanString(state.lastSyncedAtMs).toString()
                    } else {
                        stringResource(R.string.hyperfox_sync_never_synced)
                    }
                    TeakSettingsCard(stringResource(R.string.hyperfox_sync_account_section)) {
                        TeakSettingsActionRow(
                            title = stringResource(R.string.hyperfox_sync_device_name),
                            trailing = state.deviceName.ifBlank { "-" },
                            onClick = { showRenameDialog = true },
                        )
                        TeakSettingsValueRow(
                            title = stringResource(R.string.hyperfox_sync_last_synced),
                            value = lastSyncedLabel,
                        )
                        TeakSettingsActionRow(
                            title = if (state.syncing) {
                                stringResource(R.string.hyperfox_sync_syncing)
                            } else {
                                stringResource(R.string.hyperfox_sync_now)
                            },
                            color = colors.primary,
                            onClick = { if (!state.syncing) actions.syncNow() },
                        )
                    }
                }

                item(key = "sync_engines_card") {
                    TeakSettingsCard(stringResource(R.string.hyperfox_sync_engines_section)) {
                        SyncEngineType.entries.forEach { engine ->
                            TeakSettingsSwitchRow(
                                title = stringResource(engineLabelRes(engine)),
                                checked = engine in state.enabledEngines,
                                onCheckedChange = { enabled -> actions.toggleEngine(engine, enabled) },
                            )
                        }
                    }
                }

                item(key = "sync_devices_card") {
                    TeakSettingsCard(stringResource(R.string.hyperfox_sync_devices_section)) {
                        if (state.syncedDevices.isEmpty()) {
                            Text(
                                text = stringResource(R.string.hyperfox_sync_devices_empty),
                                fontSize = 14.sp,
                                color = colors.onBackgroundVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            )
                        } else {
                            state.syncedDevices.forEachIndexed { idx, device ->
                                SyncedDeviceRow(
                                    device = device,
                                    onOpenTab = actions::openSyncedTab,
                                )
                                if (idx < state.syncedDevices.lastIndex) {
                                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                                }
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        TeakSettingsActionRow(
                            title = stringResource(R.string.hyperfox_sync_refresh_tabs),
                            onClick = actions::refreshSyncedTabs,
                        )
                    }
                }

                item(key = "sync_sign_out_card") {
                    TeakSettingsCard {
                        TeakSettingsActionRow(
                            title = stringResource(R.string.hyperfox_sync_sign_out),
                            color = HyperDanger,
                            onClick = { showSignOutDialog = true },
                        )
                    }
                }
            }
        }
    }

    if (showRenameDialog) {
        var nameDraft by remember(state.deviceName) { mutableStateOf(state.deviceName) }
        AlertDialog(
            show = true,
            onDismissRequest = { showRenameDialog = false },
            miuixTitle = stringResource(R.string.hyperfox_sync_device_name_edit_title),
            renderTextContentInMiuix = true,
            text = {
                TextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = stringResource(R.string.hyperfox_sync_device_name_hint),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(
                    enabled = nameDraft.trim().isNotEmpty(),
                    onClick = {
                        actions.updateDeviceName(nameDraft.trim())
                        showRenameDialog = false
                    },
                    miuixText = stringResource(R.string.save),
                    primary = true,
                ) {}
            },
            dismissButton = {
                TextButton(
                    onClick = { showRenameDialog = false },
                    miuixText = stringResource(R.string.cancel),
                ) {}
            },
        )
    }

    if (showSignOutDialog) {
        AlertDialog(
            show = true,
            onDismissRequest = { showSignOutDialog = false },
            miuixTitle = stringResource(R.string.hyperfox_sync_sign_out_title),
            miuixSummary = stringResource(R.string.hyperfox_sync_sign_out_message),
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutDialog = false
                        actions.signOut()
                    },
                    miuixText = stringResource(R.string.hyperfox_sync_sign_out),
                    destructive = true,
                ) {}
            },
            dismissButton = {
                TextButton(
                    onClick = { showSignOutDialog = false },
                    miuixText = stringResource(R.string.cancel),
                ) {}
            },
        )
    }
}

@Composable
private fun SignedOutHeroCard(
    onSignInWeb: () -> Unit,
    onPairQr: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    HyperCard(
        horizontalMargin = 0.dp,
        insideMargin = PaddingValues(20.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                MidoriIconOnBackground(
                    shape = TeakContinuousCornerShape(16.dp),
                    modifier = Modifier.size(52.dp),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = stringResource(R.string.hyperfox_sync_hero_title),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.hyperfox_app_name),
                        fontSize = 12.5.sp,
                        color = colors.primary,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            Text(
                text = stringResource(R.string.hyperfox_sync_hero_desc),
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = colors.onBackgroundVariant,
            )

            HyperPrimaryButton(
                text = stringResource(R.string.hyperfox_sync_sign_in_web),
                leadingIcon = R.drawable.icons_account,
                onClick = onSignInWeb,
                modifier = Modifier.fillMaxWidth(),
            )

            HyperSecondaryButton(
                text = stringResource(R.string.hyperfox_sync_pair_qr),
                leadingIcon = R.drawable.icons_sync_qr,
                onClick = onPairQr,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SignedInProfileCard(state: FirefoxSyncUiState) {
    val colors = MiuixTheme.colorScheme
    val displayName = state.displayName.ifBlank {
        state.email.ifBlank { stringResource(R.string.hyperfox_sync_default_name) }
    }
    var avatarLoaded by remember(state.avatarUrl) { mutableStateOf(false) }

    HyperCard(
        horizontalMargin = 0.dp,
        insideMargin = PaddingValues(18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(colors.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                if (!avatarLoaded) {
                    Text(
                        text = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "F",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.primary,
                    )
                }
                if (!state.avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = state.avatarUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        onSuccess = { avatarLoaded = true },
                        onError = { avatarLoaded = false },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = displayName,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (state.email.isNotBlank() && state.email != displayName) {
                    Text(
                        text = state.email,
                        fontSize = 13.sp,
                        color = colors.onBackgroundVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (state.syncing) {
                TeakLoadingIndicator(size = 20.dp)
            } else {
                HyperTagPill(
                    text = stringResource(R.string.sync_on),
                    tint = colors.primary,
                )
            }
        }
    }
}

@Composable
private fun SyncedDeviceRow(
    device: SyncedDeviceUi,
    onOpenTab: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    var expanded by remember(device.id) { mutableStateOf(false) }

    val deviceIcon = when (device.type.lowercase()) {
        "desktop" -> R.drawable.icons_laptop
        "tablet" -> R.drawable.icons_grid
        else -> R.drawable.icons_internet
    }
    val typeLabel = when (device.type.lowercase()) {
        "desktop" -> stringResource(R.string.hyperfox_sync_device_type_desktop)
        "tablet" -> stringResource(R.string.hyperfox_sync_device_type_tablet)
        else -> stringResource(R.string.hyperfox_sync_device_type_mobile)
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = device.tabs.isNotEmpty()) { expanded = !expanded }
                .padding(horizontal = 16.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(TeakContinuousCornerShape(10.dp))
                    .background(colors.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(deviceIcon),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(19.dp),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = device.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$typeLabel · ${stringResource(R.string.hyperfox_sync_device_tabs_count, device.tabs.size)}",
                    fontSize = 12.5.sp,
                    color = colors.onBackgroundVariant,
                )
            }

            if (device.tabs.isNotEmpty()) {
                Icon(
                    painter = painterResource(
                        if (expanded) R.drawable.icons_chevron_down_small else R.drawable.icons_chevron_forward,
                    ),
                    contentDescription = null,
                    tint = colors.onBackgroundVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        AnimatedVisibility(visible = expanded && device.tabs.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 52.dp, end = 16.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                device.tabs.take(12).forEach { tab ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(TeakContinuousCornerShape(12.dp))
                            .background(colors.surfaceVariant.copy(alpha = 0.5f))
                            .clickable { onOpenTab(tab.url) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = tab.title.ifBlank { tab.url },
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = tab.url,
                            fontSize = 11.5.sp,
                            color = colors.onBackgroundVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private fun engineLabelRes(engine: SyncEngineType): Int = when (engine) {
    SyncEngineType.BOOKMARKS -> R.string.hyperfox_sync_engine_bookmarks
    SyncEngineType.HISTORY -> R.string.hyperfox_sync_engine_history
    SyncEngineType.TABS -> R.string.hyperfox_sync_engine_tabs
    SyncEngineType.PASSWORDS -> R.string.hyperfox_sync_engine_passwords
    SyncEngineType.AUTOFILL -> R.string.hyperfox_sync_engine_autofill
}
