package org.midorinext.android.ui.tabs

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import mozilla.components.browser.state.state.TabSessionState
import mozilla.components.browser.thumbnails.storage.ThumbnailStorage
import org.midorinext.android.ui.animation.reduceMotionRequested

@Composable
fun TabList(
    tabs: List<TabSessionState>,
    state: LazyListState,
    selectedTabId: String?,
    thumbnailStorage: ThumbnailStorage,
    onTabSelected: (tab: TabSessionState) -> Unit,
    onTabDeleted: (tab: TabSessionState) -> Unit,
    modifier: Modifier = Modifier,
    selectionMode: Boolean = false,
    selectedTabIds: Set<String> = emptySet(),
    onTabSelectionChange: (String) -> Unit = {},
    onTabLongPressed: (TabSessionState) -> Unit = {},
    topPadding: Dp = 8.dp,
    header: (@Composable () -> Unit)? = null,
) {
    val animationsEnabled = !reduceMotionRequested()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyColumn(
        state = state,
        contentPadding = PaddingValues(top = topPadding, bottom = navBarBottom + 116.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("tabs_list"),
    ) {
        if (header != null) {
            item(key = "tabs_page_header", contentType = "page_header") {
                header()
            }
        }
        itemsIndexed(
            items = tabs,
            key = { _, tab -> tab.id },
            contentType = { _, _ -> "tab" },
        ) { _, tab ->
            TabRow(
                tab = tab,
                selected = tab.id == selectedTabId,
                thumbnailStorage = thumbnailStorage,
                onSelected = onTabSelected,
                onDeleted = onTabDeleted,
                selectionMode = selectionMode,
                isSelectedForGrouping = tab.id in selectedTabIds,
                onLongPressed = onTabLongPressed,
                modifier = if (animationsEnabled) Modifier.animateItem() else Modifier,
            )
        }
    }
}
