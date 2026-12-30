package org.midorinext.android.ui.preferences

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aritxonly.teak.common.settings.TeakSettingsCard
import mozilla.components.concept.engine.Engine
import org.midorinext.android.R
import org.midorinext.android.ui.MidoriApplicationViewModel
import org.midorinext.android.ui.preferences.widgets.PreferenceSelectionPopup
import org.midorinext.android.ui.widgets.HyperPrimaryButton
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private data class ClearBrowsingDataOption(
    @StringRes val label: Int,
    var checked: Boolean,
    val value: Int,
)

@Composable
fun ClearDataPreference(
    viewModel: PreferencesViewModel,
    applicationViewModel: MidoriApplicationViewModel,
) {
    val prefs by viewModel.clearDataPreferences.collectAsStateWithLifecycle()

    val browsingDataOptions = remember(prefs.browsingData) {
        val allChecked = prefs.browsingData.contains(Engine.BrowsingData.ALL)
        listOf(
            ClearBrowsingDataOption(
                label = R.string.cleardata_cache,
                checked = allChecked || prefs.browsingData.contains(Engine.BrowsingData.allCaches().types),
                value = Engine.BrowsingData.allCaches().types,
            ),
            ClearBrowsingDataOption(
                R.string.cleardata_cookies,
                allChecked || prefs.browsingData.contains(Engine.BrowsingData.COOKIES),
                Engine.BrowsingData.COOKIES,
            ),
            ClearBrowsingDataOption(
                R.string.cleardata_sessions,
                allChecked || prefs.browsingData.contains(Engine.BrowsingData.AUTH_SESSIONS),
                Engine.BrowsingData.AUTH_SESSIONS,
            ),
            ClearBrowsingDataOption(
                R.string.cleardata_storage,
                allChecked || prefs.browsingData.contains(Engine.BrowsingData.DOM_STORAGES),
                Engine.BrowsingData.DOM_STORAGES,
            ),
            ClearBrowsingDataOption(
                R.string.cleardata_permissions,
                allChecked || prefs.browsingData.contains(Engine.BrowsingData.PERMISSIONS),
                Engine.BrowsingData.PERMISSIONS,
            ),
        )
    }

    PreferenceSelectionPopup(
        label = R.string.cleardata_settings_label,
        leadingIcon = R.drawable.icons_trash,
        fullscreenPopup = true,
        popupContent = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TeakSettingsCard {
                    CheckBoxRow(
                        label = R.string.cleardata_allsites,
                        checked = prefs.browsingData.contains(Engine.BrowsingData.ALL) ||
                            browsingDataOptions.all { it.checked },
                        onCheckedChange = { checked ->
                            viewModel.updateClearDataPreferences(
                                prefs.copy(
                                    browsingData = if (checked) Engine.BrowsingData.all() else Engine.BrowsingData.none(),
                                ),
                            )
                        },
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    Column(modifier = Modifier.padding(start = 18.dp)) {
                        browsingDataOptions.forEach { option ->
                            CheckBoxRow(
                                label = option.label,
                                checked = option.checked,
                                onCheckedChange = { checked ->
                                    option.checked = checked
                                    viewModel.updateClearDataPreferences(
                                        prefs.copy(
                                            browsingData = Engine.BrowsingData.select(
                                                *browsingDataOptions
                                                    .filter { it.checked }
                                                    .map { it.value }
                                                    .toIntArray(),
                                            ),
                                        ),
                                    )
                                },
                            )
                        }
                    }
                }

                TeakSettingsCard {
                    CheckBoxRow(
                        label = R.string.history,
                        checked = prefs.history,
                        onCheckedChange = {
                            viewModel.updateClearDataPreferences(prefs.copy(history = it))
                        },
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    CheckBoxRow(
                        label = R.string.cleardata_tabs,
                        checked = prefs.tabs,
                        onCheckedChange = {
                            viewModel.updateClearDataPreferences(prefs.copy(tabs = it))
                        },
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    CheckBoxRow(
                        label = R.string.cleardata_tabs_private,
                        checked = true,
                        enabled = false,
                    )
                }

                var zapEnabled by remember { mutableStateOf(true) }
                val clearDataDoneString = stringResource(id = R.string.cleardata_done)
                Spacer(Modifier.height(8.dp))
                HyperPrimaryButton(
                    text = stringResource(R.string.cleardata_use_now),
                    leadingIcon = R.drawable.icons_zap_night,
                    enabled = zapEnabled,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        applicationViewModel.zap(from = "Settings") { success ->
                            if (success) {
                                applicationViewModel.showSnackbar(clearDataDoneString)
                                zapEnabled = false
                            }
                        }
                    },
                )
                Spacer(Modifier.height(16.dp))
            }
        },
    )
}

@Composable
fun CheckBoxRow(
    @StringRes label: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit = {},
    enabled: Boolean = true,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 13.dp),
    ) {
        Checkbox(
            state = ToggleableState(checked),
            onClick = if (enabled) {
                { onCheckedChange(!checked) }
            } else {
                null
            },
            enabled = enabled,
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(id = label),
            fontSize = 15.5.sp,
            color = if (enabled) colors.onSurface else colors.disabledOnSurface,
        )
    }
}

fun Engine.BrowsingData.Companion.none() = select(0)
