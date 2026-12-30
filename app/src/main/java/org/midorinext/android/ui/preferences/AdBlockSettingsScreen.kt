package org.midorinext.android.ui.preferences

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aritxonly.teak.common.modal.AlertDialog
import com.aritxonly.teak.common.modal.TextButton
import com.aritxonly.teak.common.settings.TeakSettingsCard
import dagger.hilt.android.lifecycle.HiltViewModel
import org.midorinext.android.R
import org.midorinext.android.adblock.AdBlockSettings
import org.midorinext.android.adblock.BlockingLevel
import org.midorinext.android.adblock.hostOf
import org.midorinext.android.ui.preferences.widgets.PreferenceRow
import org.midorinext.android.ui.preferences.widgets.PreferenceToggle
import org.midorinext.android.ui.theme.HyperDanger
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import javax.inject.Inject

@HiltViewModel
class AdBlockSettingsViewModel @Inject constructor(
    val settings: AdBlockSettings,
) : ViewModel()

@Composable
fun AdBlockSettingsScreen(
    onSites: () -> Unit,
    viewModel: AdBlockSettingsViewModel = hiltViewModel(),
) {
    val config by viewModel.settings.state.collectAsStateWithLifecycle()
    val colors = MiuixTheme.colorScheme

    PreferenceScreenScaffold(title = stringResource(R.string.adblock_settings_title)) {
        item(key = "adblock_level") {
            TeakSettingsCard(stringResource(R.string.adblock_default_level)) {
                BlockingLevel.entries.forEachIndexed { idx, level ->
                    BlockingLevelRow(level, config.level) { viewModel.settings.setLevel(level) }
                    if (idx < BlockingLevel.entries.lastIndex) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
        }

        item(key = "adblock_exceptions") {
            TeakSettingsCard(stringResource(R.string.adblock_exceptions)) {
                SettingsNavRow(
                    label = R.string.adblock_manage_sites,
                    onClicked = onSites,
                )
            }
        }

        item(key = "adblock_sources") {
            TeakSettingsCard(stringResource(R.string.adblock_sources)) {
                PreferenceToggle(
                    label = R.string.adblock_gecko_source,
                    description = R.string.adblock_gecko_source_description,
                    value = config.builtInTrackers,
                    onValueChange = viewModel.settings::setBuiltInTrackers,
                )
                PreferenceToggle(
                    label = R.string.adblock_strict,
                    description = R.string.adblock_strict_description,
                    value = config.strict,
                    onValueChange = viewModel.settings::setStrict,
                )
            }
        }

        item(key = "adblock_note") {
            Text(
                text = stringResource(R.string.adblock_scope_note),
                fontSize = 12.5.sp,
                lineHeight = 18.sp,
                color = colors.onBackgroundVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 14.dp),
            )
        }
    }
}

@Composable
internal fun BlockingLevelRow(level: BlockingLevel, selected: BlockingLevel, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    val isSelected = level == selected
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(level.label()),
            fontSize = 15.5.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isSelected) colors.primary else colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (isSelected) colors.primary else Color.Transparent)
                .border(
                    width = if (isSelected) 0.dp else 1.8.dp,
                    color = if (isSelected) Color.Transparent else colors.outline,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (isSelected) {
                Icon(
                    painter = painterResource(R.drawable.icons_check),
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

internal fun BlockingLevel.label(): Int = when (this) {
    BlockingLevel.OFF -> R.string.adblock_level_off
    BlockingLevel.TRACKERS -> R.string.adblock_level_trackers
    BlockingLevel.TRACKERS_AND_ADS -> R.string.adblock_level_trackers_ads
}

@Composable
fun AdBlockSitesScreen(viewModel: AdBlockSettingsViewModel = hiltViewModel()) {
    val config by viewModel.settings.state.collectAsStateWithLifecycle()
    val colors = MiuixTheme.colorScheme
    var showAdd by remember { mutableStateOf(false) }
    var site by remember { mutableStateOf("") }
    var editingHost by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf(BlockingLevel.OFF) }
    var invalid by remember { mutableStateOf(false) }

    PreferenceScreenScaffold(title = stringResource(R.string.adblock_manage_sites)) {
        item(key = "adblock_add") {
            TeakSettingsCard {
                PreferenceRow(
                    label = R.string.adblock_add_site,
                    leadingIcon = R.drawable.icons_add_tab,
                    onClicked = {
                        site = ""
                        editingHost = null
                        selected = BlockingLevel.OFF
                        invalid = false
                        showAdd = true
                    },
                )
            }
        }

        item(key = "adblock_sites_list") {
            val entries = config.siteLevels.toSortedMap().entries.toList()
            TeakSettingsCard(stringResource(R.string.adblock_exceptions)) {
                if (entries.isEmpty()) {
                    Text(
                        text = stringResource(R.string.adblock_no_sites),
                        fontSize = 14.sp,
                        color = colors.onBackgroundVariant,
                        modifier = Modifier.padding(16.dp),
                    )
                } else {
                    entries.forEachIndexed { idx, (host, level) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    site = host
                                    editingHost = host
                                    selected = level
                                    invalid = false
                                    showAdd = true
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = host,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.onSurface,
                                )
                                Text(
                                    text = stringResource(level.label()),
                                    fontSize = 12.5.sp,
                                    color = colors.onBackgroundVariant,
                                )
                            }
                            Text(
                                text = stringResource(R.string.adblock_remove),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = HyperDanger,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { viewModel.settings.setSiteLevel(host, null) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                        if (idx < entries.lastIndex) {
                            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AlertDialog(
            show = true,
            onDismissRequest = { showAdd = false },
            miuixTitle = stringResource(if (editingHost == null) R.string.adblock_add_site else R.string.adblock_manage_sites),
            renderTextContentInMiuix = true,
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextField(
                        value = site,
                        onValueChange = {
                            site = it
                            invalid = false
                        },
                        label = stringResource(R.string.adblock_site_domain),
                        enabled = editingHost == null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (invalid) {
                        Text(
                            text = stringResource(R.string.adblock_invalid_site),
                            fontSize = 12.5.sp,
                            color = HyperDanger,
                        )
                    }
                    BlockingLevel.entries.forEach { level ->
                        BlockingLevelRow(level, selected) { selected = level }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val host = hostOf("https://${site.trim()}")
                        if (host == null || site.contains('/') || site.contains(':')) {
                            invalid = true
                        } else {
                            viewModel.settings.setSiteLevel(host, selected)
                            showAdd = false
                            site = ""
                        }
                    },
                    miuixText = stringResource(R.string.adblock_add),
                    primary = true,
                ) {}
            },
            dismissButton = {
                TextButton(
                    onClick = { showAdd = false },
                    miuixText = stringResource(R.string.adblock_cancel),
                ) {}
            },
        )
    }
}
