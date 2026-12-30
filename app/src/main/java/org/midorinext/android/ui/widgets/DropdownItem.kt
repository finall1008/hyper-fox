package org.midorinext.android.ui.widgets

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun DropdownItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    trailing: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    val colors = MiuixTheme.colorScheme
    DropdownMenuItem(
        text = {
            Text(
                text = text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Normal,
                color = if (enabled) colors.onSurface else colors.disabledOnSurface,
            )
        },
        leadingIcon = icon?.let { resId ->
            {
                Icon(
                    painter = painterResource(id = resId),
                    contentDescription = text,
                    modifier = Modifier.size(19.dp),
                )
            }
        },
        trailingIcon = trailing,
        colors = MenuDefaults.itemColors(
            textColor = colors.onSurface,
            leadingIconColor = colors.onSurfaceVariantSummary,
            trailingIconColor = colors.onSurfaceVariantSummary,
            disabledTextColor = colors.disabledOnSurface,
            disabledLeadingIconColor = colors.disabledOnSurface,
            disabledTrailingIconColor = colors.disabledOnSurface,
        ),
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
    )
}
