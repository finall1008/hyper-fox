package org.midorinext.android.ui.preferences.widgets

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.aritxonly.teak.common.settings.TeakSettingsDropdownRow

@Composable
fun <T> PreferenceRadioSelectionPopup(
    @StringRes label: Int,
    options: List<RadioButtonOption<T>>,
    value: T,
    onValueChange: (T) -> Unit,
) {
    if (options.isEmpty()) return
    val labels = options.map { stringResource(it.label) }
    val selectedIndex = options.indexOfFirst { it.value == value }.coerceAtLeast(0)
    TeakSettingsDropdownRow(
        title = stringResource(label),
        options = labels,
        selected = selectedIndex,
        onSelected = { idx ->
            options.getOrNull(idx)?.let { onValueChange(it.value) }
        },
    )
}
