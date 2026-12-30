package org.midorinext.android.ui.preferences.widgets

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aritxonly.teak.common.settings.TeakSettingsSwitchRow
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Switch

@Composable
fun PreferenceToggle(
    @StringRes label: Int,
    @StringRes description: Int? = null,
    value: Boolean,
    onValueChange: (Boolean) -> Unit,
    @DrawableRes leadingIcon: Int? = null,
    modifier: Modifier = Modifier,
) {
    val titleText = stringResource(label)
    val summaryText = description?.let { stringResource(it) }
    if (leadingIcon == null) {
        TeakSettingsSwitchRow(
            title = titleText,
            description = summaryText.orEmpty(),
            checked = value,
            onCheckedChange = onValueChange,
        )
    } else {
        BasicComponent(
            title = titleText,
            summary = summaryText,
            startAction = { PreferenceLeadingBadge(leadingIcon) },
            endActions = {
                Switch(
                    checked = value,
                    onCheckedChange = onValueChange,
                )
            },
            onClick = { onValueChange(!value) },
            modifier = modifier,
        )
    }
}
