package org.midorinext.android.ui.bookmarks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import com.aritxonly.teak.common.modal.AlertDialog
import com.aritxonly.teak.common.modal.TextButton
import mozilla.components.concept.storage.BookmarkNode
import mozilla.components.concept.storage.BookmarkNodeType
import org.midorinext.android.R
import org.midorinext.android.diagnostics.ScenarioMetrics
import org.midorinext.android.storage.bookmarks.BookmarkFolderChoice
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val FolderRowShape = TeakContinuousCornerShape(14.dp)

@Composable
fun BookmarkMoveDialog(
    item: BookmarkNode,
    viewModel: BookmarksScreenViewModel,
    onDismiss: () -> Unit = {},
    onSubmit: (toGuid: String?) -> Unit = {},
) {
    var selectedFolderGuid by remember(item.guid) { mutableStateOf(item.parentGuid) }
    var path by remember(item.guid) { mutableStateOf(emptyList<BookmarkFolderChoice>()) }
    LaunchedEffect(item.guid) { path = viewModel.destinationAncestors(item.parentGuid) }

    val dialogTitle = stringResource(
        R.string.bookmarks_move_x_to,
        stringResource(
            if (item.type == BookmarkNodeType.ITEM) R.string.bookmarks_bookmark else R.string.bookmarks_folder,
        ),
    )

    AlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        miuixTitle = dialogTitle,
        renderTextContentInMiuix = true,
        text = {
            val parent = path.lastOrNull()
            if (parent != null) {
                val folders = remember(parent.guid) { viewModel.destinationFolders(parent.guid) }
                    .collectAsLazyPagingItems()
                val retainedFolders = folders.itemCount
                SideEffect {
                    ScenarioMetrics.rows(ScenarioMetrics.Rows.FOLDER_PICKER, retainedFolders)
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(count = path.size, key = { "ancestor-${path[it].guid}" }) { index ->
                        val folder = path[index]
                        FolderDestinationRow(
                            folder = folder,
                            selected = selectedFolderGuid,
                            onSelected = { selectedFolderGuid = folder.guid },
                            onExpand = { path = path.take(index + 1) },
                        )
                    }
                    items(count = folders.itemCount, key = folders.itemKey { it.guid }) { index ->
                        val folder = folders[index] ?: return@items
                        if (folder.guid != item.guid) {
                            FolderDestinationRow(
                                folder = folder,
                                selected = selectedFolderGuid,
                                onSelected = { selectedFolderGuid = folder.guid },
                                onExpand = { path = path + folder },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSubmit(selectedFolderGuid)
                    onDismiss()
                },
                miuixText = stringResource(R.string.save),
                primary = true,
            ) {}
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                miuixText = stringResource(R.string.cancel),
            ) {}
        },
    )
}

@Composable
private fun FolderDestinationRow(
    folder: BookmarkFolderChoice,
    selected: String?,
    onSelected: () -> Unit,
    onExpand: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val isSelected = selected == folder.guid
    val fg = if (isSelected) colors.primary else colors.onSurface
    val bg = if (isSelected) colors.primary.copy(alpha = 0.14f) else Color.Transparent

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(FolderRowShape)
            .background(bg)
            .clickable(onClick = onSelected)
            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.icons_folder),
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = folder.title.orEmpty(),
            fontSize = 15.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (folder.hasChildren) {
            IconButton(
                onClick = onExpand,
                minWidth = 34.dp,
                minHeight = 34.dp,
            ) {
                Icon(
                    painter = painterResource(R.drawable.icons_chevron_forward),
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
