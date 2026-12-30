package org.midorinext.android.ui.tabs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import com.aritxonly.teak.common.modal.TeakAnchoredGlassMenu
import mozilla.components.browser.state.state.TabSessionState
import mozilla.components.browser.thumbnails.storage.ThumbnailStorage
import org.midorinext.android.R
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun GroupCount(group: SmartTabGroup) {
    Surface(
        color = group.color.toComposeColor(),
        contentColor = Color.White,
        shape = CircleShape,
        modifier = Modifier.size(24.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = group.tabs.size.toString(),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
internal fun ExpandedTabGroup(
    group: SmartTabGroup,
    thumbnailStorage: ThumbnailStorage,
    modifier: Modifier,
    carousel: Boolean,
    previewHeight: Dp?,
    selectionMode: Boolean,
    dragging: Boolean,
    onCollapse: () -> Unit,
    onNewTab: () -> Unit,
    onUngroup: () -> Unit,
    onEdit: () -> Unit,
    onSelect: () -> Unit,
    onClose: () -> Unit,
    tabContent: @Composable (TabSessionState, Modifier, Dp?) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    var menuAnchor by remember { mutableStateOf(Rect.Zero) }

    Surface(
        modifier = modifier.testTag("tab_group_expanded:${group.id}"),
        shape = TeakContinuousCornerShape(22.dp),
        color = colors.surfaceContainer,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                GroupCount(group)
                Text(
                    text = group.name,
                    modifier = Modifier.weight(1f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = onCollapse, modifier = Modifier.testTag("tab_group_collapse:${group.id}")) {
                    Icon(
                        painterResource(R.drawable.icons_arrow_up),
                        stringResource(R.string.tabs_collapse_group),
                        tint = colors.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
                if (!selectionMode) {
                    IconButton(onClick = onNewTab, modifier = Modifier.testTag("tab_group_new_tab:${group.id}")) {
                        Icon(
                            painterResource(R.drawable.icons_add_tab),
                            stringResource(R.string.tabs_new_tab_in_group),
                            tint = colors.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Box(modifier = Modifier.onGloballyPositioned { menuAnchor = it.boundsInWindow() }) {
                    IconButton(
                        onClick = { menu = true },
                        modifier = Modifier.testTag("tab_group_menu:${group.id}"),
                    ) {
                        Icon(
                            painterResource(R.drawable.icons_more_vertical),
                            stringResource(R.string.browser_manage_tab_group),
                            tint = colors.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
            if (carousel) {
                BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                    val width = maxWidth - 40.dp
                    val state = rememberLazyListState(initialFirstVisibleItemIndex = group.tabs.lastIndex)
                    var previousCount by remember { mutableIntStateOf(group.tabs.size) }
                    LaunchedEffect(group.tabs.size) {
                        if (group.tabs.size > previousCount) state.animateScrollToItem(group.tabs.lastIndex)
                        previousCount = group.tabs.size
                    }
                    LazyRow(
                        state = state,
                        userScrollEnabled = !dragging,
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tab_group_tabs:${group.id}"),
                    ) {
                        items(group.tabs, key = { it.id }) { tab -> tabContent(tab, Modifier.width(width), previewHeight) }
                    }
                }
            } else {
                BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                    val headerHeight = tabCardHeaderHeight()
                    val columns = (maxWidth / 150.dp).toInt().coerceAtLeast(1)
                    val itemWidth = (maxWidth - 12.dp * (columns - 1)) / columns
                    val rows = (group.tabs.size + columns - 1) / columns
                    val height = ((itemWidth / 0.76f + maxOf(60.dp, headerHeight + 8.dp)) * rows + 12.dp * rows)
                        .coerceAtMost(LocalConfiguration.current.screenHeightDp.dp * 0.65f)
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        userScrollEnabled = !dragging,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(height)
                            .testTag("tab_group_tabs:${group.id}"),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 12.dp),
                    ) {
                        gridItems(group.tabs, key = { it.id }) { tab -> tabContent(tab, Modifier, null) }
                    }
                }
            }
        }
    }

    TeakAnchoredGlassMenu(
        visible = menu,
        onDismiss = { menu = false },
        anchorInWindow = menuAnchor,
        minWidth = 196.dp,
    ) {
        GroupMenuItem(label = stringResource(R.string.tabs_ungroup)) {
            menu = false
            onUngroup()
        }
        GroupMenuItem(label = stringResource(R.string.browser_edit_tab_group), icon = R.drawable.icons_edit) {
            menu = false
            onEdit()
        }
        GroupMenuItem(label = stringResource(R.string.tab_tray_select_tabs), icon = R.drawable.icons_checkbox_unchecked) {
            menu = false
            onSelect()
        }
        GroupMenuItem(
            label = stringResource(R.string.browser_close_all_tabs),
            icon = R.drawable.icons_close,
            destructive = true,
        ) {
            menu = false
            onClose()
        }
    }
}

@Composable
private fun GroupMenuItem(
    label: String,
    icon: Int? = null,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val fg = if (destructive) MaterialTheme.colorScheme.error else colors.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(text = label, color = fg, fontSize = 15.sp, modifier = Modifier.weight(1f))
    }
}
