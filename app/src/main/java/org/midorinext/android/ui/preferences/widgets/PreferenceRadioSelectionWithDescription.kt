package org.midorinext.android.ui.preferences.widgets

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.modal.MiuixBottomSheet
import com.aritxonly.teak.common.modal.SheetHeight
import com.aritxonly.teak.common.settings.TeakSettingsActionRow
import org.midorinext.android.R
import org.midorinext.android.ui.widgets.HyperGroupedCard
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

data class RadioButtonOptionWithDescription<T>(
    val value: T,
    @StringRes val label: Int,
    @StringRes val description: Int? = null,
    val icon: @Composable () -> Unit = {},
)

@Composable
fun <T> PreferenceRadioButtonSelectorWithDescription(
    options: List<RadioButtonOptionWithDescription<T>>,
    value: T,
    onValueChange: (T) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            val selected = value == option.value
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onValueChange(option.value) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = stringResource(option.label),
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 15.5.sp,
                        color = if (selected) colors.primary else colors.onSurface,
                    )
                    if (option.description != null) {
                        Text(
                            text = stringResource(option.description),
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = colors.onBackgroundVariant,
                        )
                    }
                }
                Box { option.icon() }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(colors.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.icons_check),
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                } else {
                    Spacer(Modifier.width(24.dp))
                }
            }
            if (index < options.lastIndex) {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}

@Composable
fun <T> PreferenceRadioSelectionPopupWithDescription(
    @StringRes label: Int,
    options: List<RadioButtonOptionWithDescription<T>>,
    value: T,
    onValueChange: (T) -> Unit,
) {
    var showSheet by remember { mutableStateOf(false) }
    val selectedOption = options.find { it.value == value }

    TeakSettingsActionRow(
        title = stringResource(label),
        trailing = selectedOption?.let { stringResource(it.label) }.orEmpty(),
        onClick = { showSheet = true },
    )

    MiuixBottomSheet(
        show = showSheet,
        title = stringResource(label),
        onDismissRequest = { showSheet = false },
        sheetHeight = SheetHeight.MEDIUM,
        contentFadeHeight = 8.dp,
    ) { pad ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(pad)
                .padding(bottom = 16.dp),
        ) {
            HyperGroupedCard {
                PreferenceRadioButtonSelectorWithDescription(
                    options = options,
                    value = value,
                    onValueChange = {
                        onValueChange(it)
                        showSheet = false
                    },
                )
            }
        }
    }
}
