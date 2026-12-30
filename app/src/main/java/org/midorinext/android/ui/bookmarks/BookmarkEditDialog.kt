package org.midorinext.android.ui.bookmarks

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.modal.AlertDialog
import com.aritxonly.teak.common.modal.TextButton
import mozilla.components.concept.storage.BookmarkNode
import mozilla.components.concept.storage.BookmarkNodeType
import org.midorinext.android.R
import top.yukonga.miuix.kmp.basic.TextField

@Composable
fun BookmarkEditDialog(
    item: BookmarkNode? = null,
    onDismiss: () -> Unit = {},
    onSubmit: (title: String, url: String?) -> Unit = { _, _ -> },
) {
    val placeholderTitle = stringResource(id = R.string.bookmarks_folder_title_placeholder)
    var itemTitle by remember {
        val initialText = item?.title ?: ""
        mutableStateOf(
            TextFieldValue(
                text = initialText,
                selection = TextRange(0, initialText.length),
            ),
        )
    }
    var itemUrl by remember { mutableStateOf(item?.url ?: "") }

    val context = LocalContext.current
    val allFieldsRequiredWarning = stringResource(id = R.string.all_fields_required)
    val dialogTitle = (if (item == null) stringResource(id = R.string.create) else stringResource(id = R.string.edit)) +
        " " +
        (if (item?.type == BookmarkNodeType.ITEM) {
            stringResource(id = R.string.bookmarks_bookmark)
        } else {
            stringResource(id = R.string.bookmarks_folder)
        })

    AlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        miuixTitle = dialogTitle,
        renderTextContentInMiuix = true,
        text = {
            val focusRequester = remember { FocusRequester() }
            LaunchedEffect(Unit) {
                focusRequester.requestFocus()
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextField(
                    value = itemTitle,
                    onValueChange = { itemTitle = it },
                    label = if (item?.type == BookmarkNodeType.ITEM) {
                        stringResource(R.string.bookmark_name_hint)
                    } else {
                        placeholderTitle
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
                if (item?.type == BookmarkNodeType.ITEM) {
                    TextField(
                        value = itemUrl,
                        onValueChange = { itemUrl = it },
                        label = stringResource(R.string.bookmark_url_hint),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmedTitle = itemTitle.text.trim()
                    val trimmedUrl = if (item?.type == BookmarkNodeType.ITEM) itemUrl.trim() else null
                    if (trimmedTitle.isEmpty() || (item?.type == BookmarkNodeType.ITEM && trimmedUrl.isNullOrEmpty())) {
                        Toast.makeText(context, allFieldsRequiredWarning, Toast.LENGTH_LONG).show()
                    } else {
                        onSubmit(trimmedTitle, trimmedUrl)
                        onDismiss()
                    }
                },
                miuixText = stringResource(id = R.string.save),
                primary = true,
            ) {}
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                miuixText = stringResource(id = R.string.cancel),
            ) {}
        },
    )
}
