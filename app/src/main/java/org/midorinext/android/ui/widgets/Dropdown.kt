package org.midorinext.android.ui.widgets

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val DropdownShape = TeakContinuousCornerShape(18.dp)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun Dropdown(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    focusable: Boolean = true,
    offset: DpOffset = DpOffset(8.dp, 0.dp),
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val colors = MiuixTheme.colorScheme
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        offset = offset,
        shape = DropdownShape,
        containerColor = colors.surfaceContainer,
        tonalElevation = 0.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(0.5.dp, colors.outline.copy(alpha = 0.6f)),
        properties = PopupProperties(
            focusable = focusable,
            usePlatformDefaultWidth = true,
        ),
        modifier = modifier,
    ) {
        content()
    }
}
