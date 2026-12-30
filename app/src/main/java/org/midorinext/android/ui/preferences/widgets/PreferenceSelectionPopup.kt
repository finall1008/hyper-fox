package org.midorinext.android.ui.preferences.widgets

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.modal.MiuixBottomSheet
import com.aritxonly.teak.common.modal.SheetHeight
import com.aritxonly.teak.common.modal.TeakAnchoredGlassMenu

@Composable
fun PreferenceSelectionPopup(
    @StringRes label: Int,
    popupContent: @Composable () -> Unit,
    @StringRes description: Int? = null,
    icon: (@Composable () -> Unit)? = null,
    fullscreenPopup: Boolean = false,
    disableScreenHeader: Boolean = false,
    @DrawableRes leadingIcon: Int? = null,
) {
    var showPopup by remember { mutableStateOf(false) }
    var anchorRect by remember { mutableStateOf(Rect.Zero) }

    BackHandler(showPopup) {
        showPopup = false
    }

    Box(
        modifier = Modifier.onGloballyPositioned { anchorRect = it.boundsInWindow() },
    ) {
        PreferenceRow(
            label = label,
            description = description?.let { stringResource(it) },
            leadingIcon = leadingIcon,
            trailing = icon,
            onClicked = { showPopup = true },
        )
    }

    if (fullscreenPopup) {
        MiuixBottomSheet(
            show = showPopup,
            title = if (disableScreenHeader) null else stringResource(label),
            onDismissRequest = { showPopup = false },
            sheetHeight = SheetHeight.FULL,
            contentFadeHeight = 8.dp,
        ) { pad ->
            if (disableScreenHeader) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(pad),
                ) {
                    popupContent()
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(pad)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    popupContent()
                }
            }
        }
    } else {
        TeakAnchoredGlassMenu(
            visible = showPopup,
            onDismiss = { showPopup = false },
            anchorInWindow = anchorRect,
            minWidth = 220.dp,
            maxWidth = 320.dp,
        ) {
            Box(modifier = Modifier.padding(vertical = 6.dp)) {
                popupContent()
            }
        }
    }
}
