package org.midorinext.android.ui.bookmarks

import android.content.ClipData
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import mozilla.components.concept.storage.BookmarkNode
import mozilla.components.concept.storage.BookmarkNodeType
import mozilla.components.feature.contextmenu.R as mozacR
import org.midorinext.android.R
import org.midorinext.android.diagnostics.ScenarioMetrics
import org.midorinext.android.preferences.app.BookmarkSortOrder
import org.midorinext.android.ui.widgets.EmptyPagePlaceholder
import org.midorinext.android.ui.widgets.HyperCard
import org.midorinext.android.ui.widgets.HyperMenuAction
import org.midorinext.android.ui.widgets.HyperSiteCardRow
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun BookmarksList(
    viewModel: BookmarksScreenViewModel,
    onBrowse: () -> Unit,
    lazyListState: LazyListState = rememberLazyListState(),
) {
    val bookmarks = viewModel.bookmarks.collectAsLazyPagingItems()
    val sortOrder by viewModel.sortOrder.collectAsStateWithLifecycle()
    val folder by viewModel.folder.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel.folderGuid, sortOrder) { lazyListState.scrollToItem(0) }

    var editItem by remember { mutableStateOf<BookmarkNode?>(null) }
    var moveItem by remember { mutableStateOf<BookmarkNode?>(null) }

    LazyColumn(state = lazyListState) {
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
            onSubmit = { title, url -> viewModel.editBookmark(item, title, url) },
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

internal fun LazyListScope.bookmarksListItems(
    bookmarks: LazyPagingItems<BookmarkNode>,
    folder: BookmarkNode,
    sortOrder: BookmarkSortOrder,
    viewModel: BookmarksScreenViewModel,
    onBrowse: () -> Unit,
    onEdit: (BookmarkNode) -> Unit,
    onMove: (BookmarkNode) -> Unit,
) {
    if (bookmarks.itemCount > 0 || bookmarks.loadState.refresh is LoadState.Loading) {
        items(count = bookmarks.itemCount, key = bookmarks.itemKey { it.guid }) { index ->
            val retainedRows = bookmarks.itemCount
            SideEffect {
                ScenarioMetrics.rows(ScenarioMetrics.Rows.BOOKMARKS, retainedRows)
            }
            val bookmark = bookmarks[index] ?: return@items
            BookmarkCardItem(
                bookmark = bookmark,
                sortOrder = sortOrder,
                viewModel = viewModel,
                onBrowse = onBrowse,
                onEdit = onEdit,
                onMove = onMove,
            )
            Spacer(Modifier.height(8.dp))
        }
    } else {
        item(key = "bookmarks_empty") {
            SideEffect {
                ScenarioMetrics.rows(ScenarioMetrics.Rows.BOOKMARKS, 0)
            }
            EmptyPagePlaceholder(
                icon = R.drawable.icons_bookmark,
                title = stringResource(
                    id = R.string.bookmarks_empty_title,
                    folder.title ?: stringResource(R.string.bookmarks_empty_default_folder_name),
                ),
                subtitle = stringResource(id = R.string.bookmarks_empty_message),
            )
        }
    }
}

@Composable
private fun BookmarkCardItem(
    bookmark: BookmarkNode,
    sortOrder: BookmarkSortOrder,
    viewModel: BookmarksScreenViewModel,
    onBrowse: () -> Unit,
    onEdit: (BookmarkNode) -> Unit,
    onMove: (BookmarkNode) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val clipboard = LocalClipboard.current.nativeClipboard
    val isBuiltInRoot = viewModel.isBuiltInRoot(bookmark.guid)

    val folderOrBookmarkString = when (bookmark.type) {
        BookmarkNodeType.ITEM -> stringResource(R.string.bookmarks_bookmark)
        BookmarkNodeType.FOLDER -> stringResource(R.string.bookmarks_folder)
        else -> ""
    }
    val openNewTabLabel = stringResource(mozacR.string.mozac_feature_contextmenu_open_link_in_new_tab)
    val openPrivateTabLabel = stringResource(mozacR.string.mozac_feature_contextmenu_open_link_in_private_tab)
    val copyLinkLabel = stringResource(mozacR.string.mozac_feature_contextmenu_copy_link)
    val moveUpLabel = stringResource(R.string.bookmarks_move_up)
    val moveDownLabel = stringResource(R.string.bookmarks_move_down)
    val moveToLabel = stringResource(R.string.bookmarks_move_x_to, folderOrBookmarkString)
    val editLabel = "${stringResource(R.string.edit)} $folderOrBookmarkString"
    val deleteLabel = "${stringResource(R.string.delete)} $folderOrBookmarkString"

    val menuProvider: (() -> List<HyperMenuAction>)? = if (isBuiltInRoot) {
        null
    } else {
        {
            buildList {
                if (bookmark.type == BookmarkNodeType.ITEM) {
                    add(
                        HyperMenuAction(openNewTabLabel, R.drawable.icons_add_tab) {
                            viewModel.openBookmarkTab(bookmark, forceNewTab = true)
                            onBrowse()
                        },
                    )
                    add(
                        HyperMenuAction(openPrivateTabLabel, R.drawable.icons_privacy_mask) {
                            viewModel.openBookmarkTab(bookmark, private = true)
                            onBrowse()
                        },
                    )
                    bookmark.url?.let { url ->
                        add(
                            HyperMenuAction(copyLinkLabel, R.drawable.icons_paste) {
                                clipboard.setPrimaryClip(ClipData.newRawUri(url, url.toUri()))
                            },
                        )
                    }
                }
                if (sortOrder == BookmarkSortOrder.BOOKMARK_SORT_CUSTOM) {
                    add(
                        HyperMenuAction(moveUpLabel, R.drawable.icons_arrow_up) {
                            viewModel.reorderBookmark(bookmark, -1)
                        },
                    )
                    add(
                        HyperMenuAction(moveDownLabel, R.drawable.icons_arrow_down) {
                            viewModel.reorderBookmark(bookmark, 1)
                        },
                    )
                }
                add(
                    HyperMenuAction(moveToLabel, R.drawable.icons_arrow_forward) {
                        onMove(bookmark)
                    },
                )
                add(
                    HyperMenuAction(editLabel, R.drawable.icons_edit) {
                        onEdit(bookmark)
                    },
                )
                add(
                    HyperMenuAction(deleteLabel, R.drawable.icons_trash, danger = true) {
                        viewModel.deleteBookmark(bookmark)
                    },
                )
            }
        }
    }

    when (bookmark.type) {
        BookmarkNodeType.ITEM -> {
            HyperCard(insideMargin = PaddingValues(0.dp)) {
                HyperSiteCardRow(
                    title = bookmark.title,
                    url = bookmark.url.orEmpty(),
                    browserIcons = viewModel.browserIcons,
                    onClick = {
                        viewModel.openBookmarkTab(bookmark)
                        onBrowse()
                    },
                    menuItems = menuProvider,
                )
            }
        }
        BookmarkNodeType.FOLDER -> {
            HyperCard(insideMargin = PaddingValues(0.dp)) {
                HyperSiteCardRow(
                    title = bookmark.title,
                    leadingIcon = R.drawable.icons_folder,
                    leadingTint = colors.primary,
                    leadingBackground = colors.primary.copy(alpha = 0.12f),
                    onClick = { viewModel.visitFolder(bookmark.guid) },
                    menuItems = menuProvider,
                    trailing = if (isBuiltInRoot) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.icons_chevron_forward),
                                contentDescription = null,
                                tint = colors.onBackgroundVariant,
                                modifier = Modifier
                                    .padding(end = 8.dp)
                                    .size(18.dp),
                            )
                        }
                    } else {
                        null
                    },
                )
            }
        }
        BookmarkNodeType.SEPARATOR -> {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
            )
        }
    }
}
