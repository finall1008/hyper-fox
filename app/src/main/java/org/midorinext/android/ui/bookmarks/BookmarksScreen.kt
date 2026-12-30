package org.midorinext.android.ui.bookmarks

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import com.aritxonly.teak.common.chrome.TeakTopGlassButton
import mozilla.components.concept.storage.BookmarkNode
import org.midorinext.android.R
import org.midorinext.android.preferences.app.BookmarkSortOrder
import org.midorinext.android.ui.widgets.HyperAnchoredMenu
import org.midorinext.android.ui.widgets.HyperListPage
import org.midorinext.android.ui.widgets.HyperMenuAction
import org.midorinext.android.ui.widgets.rememberHyperBackAction
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun BookmarksScreen(
    onBrowse: () -> Unit,
    viewModel: BookmarksScreenViewModel = hiltViewModel(),
) {
    val lazyListState = rememberLazyListState()
    val isRootFolder by viewModel.isRootFolder.collectAsStateWithLifecycle()
    val folder by viewModel.folder.collectAsStateWithLifecycle()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val bookmarks = viewModel.bookmarks.collectAsLazyPagingItems()
    val systemBack = rememberHyperBackAction()

    var breadcrumb by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(folder.guid, isRootFolder) {
        breadcrumb = if (isRootFolder) {
            null
        } else {
            val ancestors = viewModel.destinationAncestors(folder.parentGuid)
            ancestors.mapNotNull { it.title?.takeIf(String::isNotBlank) }
                .joinToString(" / ")
                .ifBlank { null }
        }
    }

    var editItem by remember { mutableStateOf<BookmarkNode?>(null) }
    var moveItem by remember { mutableStateOf<BookmarkNode?>(null) }

    val handleBack: () -> Unit = {
        if (!isRootFolder) {
            folder.parentGuid?.let { viewModel.visitFolder(it) } ?: systemBack()
        } else {
            systemBack()
        }
    }

    BackHandler(!isRootFolder) {
        folder.parentGuid?.let { viewModel.visitFolder(it) }
    }

    LaunchedEffect(viewModel.folderGuid, sortOrder) {
        lazyListState.scrollToItem(0)
    }

    HyperListPage(
        title = folder.title?.takeIf { it.isNotBlank() } ?: stringResource(id = R.string.bookmarks),
        subtitle = breadcrumb ?: if (isRootFolder) stringResource(R.string.hyperfox_bookmarks_root_subtitle) else null,
        onBack = handleBack,
        listState = lazyListState,
        actions = {
            BookmarkSortAction(viewModel)
            NewFolderAction(viewModel)
        },
    ) {
        item(key = "bookmarks_top_gap") {
            Spacer(Modifier.height(10.dp))
        }
        bookmarksListItems(
            bookmarks = bookmarks,
            folder = folder,
            sortOrder = sortOrder,
            viewModel = viewModel,
            onBrowse = onBrowse,
            onEdit = { editItem = it },
            onMove = { moveItem = it },
        )
    }

    editItem?.let { item ->
        BookmarkEditDialog(
            item = item,
            onSubmit = { title, url ->
                viewModel.editBookmark(item, title, url)
            },
            onDismiss = { editItem = null },
        )
    }

    moveItem?.let { item ->
        BookmarkMoveDialog(
            item = item,
            viewModel = viewModel,
            onSubmit = { to -> viewModel.moveBookmark(item, to) },
            onDismiss = { moveItem = null },
        )
    }
}

@Composable
fun NewFolderAction(viewModel: BookmarksScreenViewModel) {
    val colors = MiuixTheme.colorScheme
    var showCreateFolderDialog by remember { mutableStateOf(false) }

    TeakTopGlassButton(onClick = { showCreateFolderDialog = true }) {
        Icon(
            painter = painterResource(id = R.drawable.icons_folder_add),
            contentDescription = stringResource(R.string.hyperfox_bookmarks_new_folder),
            tint = colors.onSurface,
            modifier = Modifier.size(20.dp),
        )
    }
    if (showCreateFolderDialog) {
        BookmarkEditDialog(
            onSubmit = { title, _ ->
                viewModel.addFolder(title, viewModel.folderGuid)
            },
            onDismiss = { showCreateFolderDialog = false },
        )
    }
}

@Composable
private fun BookmarkSortAction(viewModel: BookmarksScreenViewModel) {
    val colors = MiuixTheme.colorScheme
    val selected by viewModel.sortOrder.collectAsStateWithLifecycle()
    val choices = listOf(
        BookmarkSortOrder.BOOKMARK_SORT_ALPHABETICAL to stringResource(R.string.bookmarks_sort_alphabetical),
        BookmarkSortOrder.BOOKMARK_SORT_NEWEST to stringResource(R.string.bookmarks_sort_newest),
        BookmarkSortOrder.BOOKMARK_SORT_OLDEST to stringResource(R.string.bookmarks_sort_oldest),
        BookmarkSortOrder.BOOKMARK_SORT_MODIFIED to stringResource(R.string.bookmarks_sort_modified),
        BookmarkSortOrder.BOOKMARK_SORT_ACCESSED to stringResource(R.string.bookmarks_sort_accessed),
        BookmarkSortOrder.BOOKMARK_SORT_CUSTOM to stringResource(R.string.bookmarks_sort_custom),
    )

    HyperAnchoredMenu(
        items = {
            choices.map { (order, label) ->
                HyperMenuAction(
                    label = label,
                    checked = selected == order,
                ) {
                    viewModel.sortBookmarks(order)
                }
            }
        },
        minWidth = 210.dp,
    ) { open ->
        TeakTopGlassButton(onClick = open) {
            Icon(
                painter = painterResource(id = R.drawable.icons_list),
                contentDescription = stringResource(R.string.hyperfox_bookmarks_sort),
                tint = colors.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
