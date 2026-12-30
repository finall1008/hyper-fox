package org.midorinext.android.ui.preferences.widgets

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val LeadingBadgeShape = TeakContinuousCornerShape(10.dp)

@Composable
internal fun PreferenceLeadingBadge(
    @DrawableRes iconRes: Int,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = modifier
            .size(34.dp)
            .clip(LeadingBadgeShape)
            .background(colors.primary.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
fun PreferenceRow(
    @StringRes label: Int,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    @DrawableRes leadingIcon: Int? = null,
    onClicked: (() -> Unit)? = null,
) {
    val startSlot: (@Composable () -> Unit)? = when {
        leadingIcon != null && leading != null -> {
            {
                PreferenceLeadingBadge(leadingIcon)
                leading()
            }
        }
        leadingIcon != null -> {
            { PreferenceLeadingBadge(leadingIcon) }
        }
        leading != null -> leading
        else -> null
    }
    BasicComponent(
        title = stringResource(label),
        summary = description?.takeIf { it.isNotBlank() },
        enabled = enabled,
        startAction = startSlot,
        endActions = { trailing?.invoke() },
        onClick = onClicked,
        modifier = modifier,
    )
}
