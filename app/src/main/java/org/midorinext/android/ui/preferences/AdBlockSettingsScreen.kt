package org.midorinext.android.ui.preferences

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.lifecycle.HiltViewModel
import org.midorinext.android.R
import org.midorinext.android.adblock.AdBlockSettings
import org.midorinext.android.adblock.BlockingLevel
import org.midorinext.android.adblock.hostOf
import org.midorinext.android.ui.preferences.widgets.PreferenceGroupLabel
import org.midorinext.android.ui.preferences.widgets.PreferenceRow
import org.midorinext.android.ui.preferences.widgets.PreferenceToggle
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
    PreferenceScreenScaffold(title = stringResource(R.string.adblock_settings_title)) {
        PreferenceGroupLabel(label = R.string.adblock_default_level)
        BlockingLevel.entries.forEach { level ->
            BlockingLevelRow(level, config.level) { viewModel.settings.setLevel(level) }
        }
        PreferenceGroupLabel(label = R.string.adblock_exceptions)
        PreferenceRow(label = R.string.adblock_manage_sites, onClicked = onSites)
        PreferenceGroupLabel(label = R.string.adblock_sources)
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
        Text(
            text = stringResource(R.string.adblock_scope_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
        )
    }
}

@Composable
internal fun BlockingLevelRow(level: BlockingLevel, selected: BlockingLevel, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        RadioButton(selected = level == selected, onClick = onClick)
        Text(stringResource(level.label()), style = MaterialTheme.typography.bodyLarge)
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
    var showAdd by remember { mutableStateOf(false) }
    var site by remember { mutableStateOf("") }
    var editingHost by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf(BlockingLevel.OFF) }
    var invalid by remember { mutableStateOf(false) }
    PreferenceScreenScaffold(title = stringResource(R.string.adblock_manage_sites)) {
        PreferenceRow(label = R.string.adblock_add_site, onClicked = {
            site = ""
            editingHost = null
            selected = BlockingLevel.OFF
            showAdd = true
        })
        if (config.siteLevels.isEmpty()) {
            Text(stringResource(R.string.adblock_no_sites), modifier = Modifier.padding(16.dp))
        }
        config.siteLevels.toSortedMap().forEach { (host, level) ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable {
                    site = host
                    editingHost = host
                    selected = level
                    showAdd = true
                }.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(host)
                    Text(stringResource(level.label()), style = MaterialTheme.typography.bodySmall)
                }
                TextButton(onClick = { viewModel.settings.setSiteLevel(host, null) }) {
                    Text(stringResource(R.string.adblock_remove))
                }
            }
        }
    }
    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(stringResource(if (editingHost == null) R.string.adblock_add_site else R.string.adblock_manage_sites)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = site,
                        onValueChange = { site = it; invalid = false },
                        label = { Text(stringResource(R.string.adblock_site_domain)) },
                        enabled = editingHost == null,
                        isError = invalid,
                        singleLine = true,
                    )
                    if (invalid) Text(stringResource(R.string.adblock_invalid_site), color = MaterialTheme.colorScheme.error)
                    BlockingLevel.entries.forEach { level ->
                        BlockingLevelRow(level, selected) { selected = level }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val host = hostOf("https://${site.trim()}")
                    if (host == null || site.contains('/') || site.contains(':')) invalid = true
                    else {
                        viewModel.settings.setSiteLevel(host, selected)
                        showAdd = false
                        site = ""
                    }
                }) { Text(stringResource(R.string.adblock_add)) }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text(stringResource(R.string.adblock_cancel)) } },
        )
    }
}
