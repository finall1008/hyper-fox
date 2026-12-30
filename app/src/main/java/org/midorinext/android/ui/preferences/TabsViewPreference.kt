package org.midorinext.android.ui.preferences

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aritxonly.teak.common.settings.TeakSettingsDropdownRow
import org.midorinext.android.R
import org.midorinext.android.preferences.app.TabsViewOption
import org.midorinext.android.ui.preferences.widgets.PreferenceRadioButtonSelector
import org.midorinext.android.ui.preferences.widgets.RadioButtonOption

val tabsViewOptions = mapOf(
    TabsViewOption.GRID to R.string.available_tabs_view_grid,
    TabsViewOption.LIST to R.string.available_tabs_view_list,
    TabsViewOption.CAROUSEL to R.string.available_tabs_view_carousel,
)

@Composable
fun TabsViewPreference(
    value: TabsViewOption,
    onValueChange: (TabsViewOption) -> Unit,
) {
    val entries = tabsViewOptions.entries.toList()
    val labels = entries.map { stringResource(it.value) }
    val selected = entries.indexOfFirst { it.key == value }.coerceAtLeast(0)
    TeakSettingsDropdownRow(
        title = stringResource(R.string.tabs_view_label),
        options = labels,
        selected = selected,
        onSelected = { idx ->
            entries.getOrNull(idx)?.let { onValueChange(it.key) }
        },
    )
}

@Composable
fun TabsViewPreferenceSelector(
    value: TabsViewOption,
    onValueChange: (TabsViewOption) -> Unit,
) {
    PreferenceRadioButtonSelector(
        options = tabsViewOptions.map { RadioButtonOption(it.key, it.value) },
        value = value,
        onValueChange = onValueChange,
    )
}
