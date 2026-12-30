package org.midorinext.android.ui.widgets

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.modal.AlertDialog
import com.aritxonly.teak.common.modal.TextButton
import org.midorinext.android.R
import org.midorinext.android.ui.theme.MidoriBrowserTheme
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun YesNoDialog(
    onDismissRequest: () -> Unit,
    onYes: () -> Unit,
    onNo: () -> Unit,
    title: String? = null,
    description: String? = null,
    @DrawableRes icon: Int? = null,
    yesText: String = stringResource(id = R.string.ok),
    noText: String = stringResource(id = R.string.cancel),
    additionalContent: (@Composable ColumnScope.() -> Unit)? = null,
) {
    val colors = MiuixTheme.colorScheme
    val hasCustomBody = additionalContent != null || icon != null

    AlertDialog(
        show = true,
        onDismissRequest = onDismissRequest,
        miuixTitle = title,
        miuixSummary = if (!hasCustomBody) description else null,
        renderTextContentInMiuix = hasCustomBody,
        text = if (hasCustomBody) {
            {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (icon != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(id = icon),
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    val scrollState = rememberScrollState()
                    if (scrollState.canScrollBackward) {
                        HorizontalDivider()
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(scrollState),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        description?.let {
                            Text(
                                text = it,
                                fontSize = 14.5.sp,
                                color = colors.onSurfaceVariantSummary,
                                textAlign = if (icon != null && additionalContent == null) TextAlign.Center else TextAlign.Start,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        additionalContent?.invoke(this)
                    }
                    if (scrollState.canScrollForward) {
                        HorizontalDivider()
                    }
                }
            }
        } else {
            null
        },
        dismissButton = if (noText.isNotBlank()) {
            {
                TextButton(
                    onClick = onNo,
                    miuixText = noText,
                ) {}
            }
        } else {
            null
        },
        confirmButton = {
            TextButton(
                onClick = onYes,
                miuixText = yesText,
                primary = true,
            ) {}
        },
    )
}

@Preview(name = "Complete", showSystemUi = true)
@Composable
fun YesNoDialogPreviewComplete() {
    MidoriBrowserTheme(darkTheme = true, privacy = false) {
        Box(modifier = Modifier.fillMaxSize()) {
            YesNoDialog(
                onDismissRequest = {},
                onYes = {},
                onNo = {},
                title = "Title",
                description = "Description",
                icon = R.drawable.icons_paste,
                additionalContent = {
                    TextField(value = "additional content", onValueChange = {})
                },
            )
        }
    }
}

@Preview(name = "Text only", showSystemUi = true)
@Composable
fun YesNoDialogPreviewTextOnly() {
    MidoriBrowserTheme(darkTheme = false, privacy = false) {
        Box(modifier = Modifier.fillMaxSize()) {
            YesNoDialog(
                onDismissRequest = {},
                onYes = {},
                onNo = {},
                description = stringResource(id = R.string.cleardata_confirm_text),
            )
        }
    }
}
