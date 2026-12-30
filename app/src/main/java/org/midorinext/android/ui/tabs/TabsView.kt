package org.midorinext.android.ui.tabs

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.chrome.TeakChromeDefaults
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import com.aritxonly.teak.common.chrome.TeakPageScrollState
import com.aritxonly.teak.common.chrome.TrackTeakPageScroll
import kotlinx.coroutines.flow.collectLatest
import mozilla.components.browser.icons.BrowserIcons
import mozilla.components.browser.state.state.TabSessionState
import mozilla.components.browser.thumbnails.storage.ThumbnailStorage
import org.midorinext.android.R
import org.midorinext.android.preferences.app.TabsViewOption
import org.midorinext.android.ui.animation.reduceMotionRequested
import org.midorinext.android.ui.widgets.EmptyPagePlaceholder
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SmartTabView(
    state: SmartTabsState,
    private: Boolean,
    selectedTabId: String?,
    thumbnailStorage: ThumbnailStorage,
    browserIcons: BrowserIcons,
    onTabSelected: (TabSessionState) -> Unit,
    onTabDeleted: (TabSessionState) -> Unit,
    listState: LazyListState,
    gridState: LazyGridState,
    modifier: Modifier = Modifier,
    tabsViewOption: TabsViewOption = TabsViewOption.LIST,
    selectionMode: Boolean = false,
    selectedTabIds: Set<String> = emptySet(),
    onTabSelectionChange: (String) -> Unit = {},
    onTabLongPressed: (TabSessionState) -> Unit = {},
    selectionTargetGroupId: String? = null,
    onEditGroup: (SmartTabGroup) -> Unit = {},
    onAddTabsToGroup: (SmartTabGroup) -> Unit = {},
    onDeleteGroup: (SmartTabGroup) -> Unit = {},
    onOpenGroup: (SmartTabGroup) -> Unit = {},
    onUngroup: (SmartTabGroup) -> Unit = {},
    onSelectGroup: (SmartTabGroup) -> Unit = {},
    onNewTabInGroup: (SmartTabGroup) -> Unit = {},
    expandedGroupId: String? = null,
    onCollapseGroup: () -> Unit = {},
    onTabsDropped: (Set<String>, TabDropTarget) -> Unit = { _, _ -> },
    onDragMoving: () -> Unit = {},
    onStartSelection: () -> Unit = {},
    onRemoveTabFromGroup: (String, String) -> Unit = { _, _ -> },
    carouselState: LazyListState = rememberLazyListState(),
    pageHeader: (@Composable () -> Unit)? = null,
    pageState: TeakPageScrollState? = null,
) {
    val activeTabs = state.activeTabs
    val inactiveTabs = state.inactiveTabs
    val groups = state.groups
    val animationsEnabled = !reduceMotionRequested()
    val drag = remember { TabDragState() }
    var viewport by remember { mutableStateOf(Rect.Zero) }
    val density = LocalDensity.current
    val dragEnabled = !private && selectionTargetGroupId == null
    val groupMembers = remember(groups) { groups.associate { it.id to it.tabIds } }
    val tabsById = remember(state) { (activeTabs + inactiveTabs + groups.flatMap { it.tabs }).associateBy { it.id } }
    fun target() = drag.position?.let { tabDropTarget(it, drag.movingIds, drag.tabBounds, drag.groupBounds, groupMembers) }
    val dropTarget by remember(drag, groupMembers) {
        derivedStateOf { if (drag.moving) target() else null }
    }
    val begin: (TabSessionState) -> Unit = { tab ->
        drag.begin(tab.id, if (tab.id in selectedTabIds) selectedTabIds else setOf(tab.id), drag.tabBounds[tab.id])
        if (!selectionMode) onTabLongPressed(tab)
        else if (tab.id !in selectedTabIds) onTabSelectionChange(tab.id)
    }
    val move: (Offset) -> Unit = { pointer -> if (drag.move(pointer)) onDragMoving() }
    val finish: () -> Unit = {
        if (drag.moving) target()?.let { onTabsDropped(drag.movingIds, it) }
        drag.clear()
    }
    DisposableEffect(drag) { onDispose { drag.clear() } }
    val headerOffset = if (pageHeader != null) 1 else 0
    LaunchedEffect(expandedGroupId, groups.size, tabsViewOption) {
        val index = groups.indexOfFirst { it.id == expandedGroupId }
        if (index >= 0) when (tabsViewOption) {
            TabsViewOption.CAROUSEL -> Unit
            TabsViewOption.LIST -> listState.animateScrollToItem(index + headerOffset)
            else -> gridState.animateScrollToItem(index + headerOffset)
        }
    }
    LaunchedEffect(drag, tabsViewOption, density) {
        snapshotFlow {
            val pointer = drag.position
            if (!drag.moving || pointer == null) 0f else {
                val horizontal = tabsViewOption == TabsViewOption.CAROUSEL
                val position = if (horizontal) pointer.x else pointer.y
                val start = if (horizontal) viewport.left else viewport.top
                val end = if (horizontal) viewport.right else viewport.bottom
                val edge = with(density) { 48.dp.toPx() }
                when {
                    position < start + edge -> -((start + edge - position) / edge).coerceIn(0f, 1f)
                    position > end - edge -> ((position - end + edge) / edge).coerceIn(0f, 1f)
                    else -> 0f
                }
            }
        }.collectLatest { fraction ->
            if (fraction == 0f) return@collectLatest
            var previousFrame = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                val elapsed = ((now - previousFrame) / 1_000_000f).coerceAtMost(32f)
                previousFrame = now
                val amount = with(density) { 600.dp.toPx() } * elapsed / 1000f * fraction
                when (tabsViewOption) {
                    TabsViewOption.CAROUSEL -> carouselState.scrollBy(amount)
                    TabsViewOption.LIST -> listState.scrollBy(amount)
                    else -> gridState.scrollBy(amount)
                }
            }
        }
    }

    val tabContent: @Composable (TabSessionState, Modifier, Dp?) -> Unit = { tab, itemModifier, height ->
        val boundsModifier = itemModifier.tabDropBounds(drag, tab.id)
        val selectWithoutDrag: (TabSessionState) -> Unit = { selected ->
            if (drag.tabId == null) onTabSelected(selected)
        }
        if (tabsViewOption == TabsViewOption.LIST) {
            TabRow(
                tab, tab.id == selectedTabId, thumbnailStorage, selectWithoutDrag, onTabDeleted,
                selectionMode = selectionMode, isSelectedForGrouping = tab.id in selectedTabIds,
                onLongPressed = onTabLongPressed, dragEnabled = dragEnabled, dragGestureAtParent = true,
                isBeingDragged = drag.moving && drag.tabId == tab.id,
                onDragStarted = begin, onDragPositionChanged = move, onDragFinished = finish,
                onDragCancelled = drag::clear, modifier = boundsModifier,
            )
        } else {
            TabCard(
                tab, tab.id == selectedTabId, thumbnailStorage, browserIcons, selectWithoutDrag, onTabDeleted,
                selectionMode = selectionMode, isSelectedForGrouping = tab.id in selectedTabIds,
                onLongPressed = onTabLongPressed, dragEnabled = dragEnabled, dragGestureAtParent = true,
                isBeingDragged = drag.moving && drag.tabId == tab.id,
                isDropTarget = dropTarget == TabDropTarget.Tab(tab.id),
                onDragStarted = begin, onDragPositionChanged = move, onDragFinished = finish,
                onDragCancelled = drag::clear, previewHeight = height,
                dismissVertically = tabsViewOption == TabsViewOption.CAROUSEL, modifier = boundsModifier,
            )
        }
    }
    val groupContent: @Composable (SmartTabGroup, Modifier, Dp?) -> Unit = { group, itemModifier, height ->
        val isSelected = if (selectionMode) group.tabIds.all { it in selectedTabIds }
        else selectedTabId in group.tabIds
        val groupModifier = itemModifier.tabDropBounds(drag, group.id, group = true)
        if (group.id == expandedGroupId) {
            ExpandedTabGroup(
                group, thumbnailStorage, groupModifier, tabsViewOption == TabsViewOption.CAROUSEL,
                height, selectionMode, drag.tabId != null, onCollapseGroup, { onNewTabInGroup(group) },
                { onUngroup(group) }, { onEditGroup(group) }, onStartSelection, { onDeleteGroup(group) }, tabContent,
            )
        } else {
            TabGroupCard(
                group, isSelected, thumbnailStorage,
                onOpen = { if (selectionMode) onSelectGroup(group) else onOpenGroup(group) },
                onEdit = { onEditGroup(group) }, onAddTabs = { onAddTabsToGroup(group) },
                onDelete = { onDeleteGroup(group) }, isDropTarget = dropTarget == TabDropTarget.Group(group.id),
                onBoundsChanged = {}, modifier = groupModifier,
                previewHeight = height, compact = tabsViewOption == TabsViewOption.LIST,
                selectionMode = selectionMode, onSelect = { onSelectGroup(group) },
                onUngroup = { onUngroup(group) },
            )
        }
    }

    var awaitingDragSource by remember { mutableStateOf(false) }
    val gesture = if (dragEnabled) Modifier.tabDragGestures(
        id = "tab-tray",
        onStart = { awaitingDragSource = true },
        onPosition = { position ->
            if (awaitingDragSource) {
                awaitingDragSource = false
                val id = drag.tabBounds.entries.firstOrNull { it.value.contains(position) }?.key
                tabsById[id]?.let(begin)
            }
            if (drag.tabId != null) move(position)
        },
        onEnd = { awaitingDragSource = false; finish() },
        onCancel = { awaitingDragSource = false; drag.clear() },
    ) else Modifier

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val topContentPadding = statusBarTop + TeakChromeDefaults.ContentTopPadding

    Box(modifier.onGloballyPositioned { viewport = it.boundsInWindow() }.then(gesture)) {
        when {
            state.isEmpty -> {
                LaunchedEffect(pageState) { pageState?.reset() }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(top = TeakChromeDefaults.ContentTopPadding),
                ) {
                    pageHeader?.invoke()
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(bottom = 116.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        EmptyTabsPlaceholder(private)
                    }
                }
            }
            selectionTargetGroupId != null -> {
                if (pageState != null) {
                    when (tabsViewOption) {
                        TabsViewOption.LIST -> TrackTeakPageScroll(listState, pageState)
                        TabsViewOption.GRID -> TrackTeakPageScroll(gridState, pageState)
                        else -> LaunchedEffect(pageState) { pageState.reset() }
                    }
                }
                TabView(
                    tabs = activeTabs + inactiveTabs,
                    private = private,
                    selectedTabId = selectedTabId,
                    thumbnailStorage = thumbnailStorage,
                    browserIcons = browserIcons,
                    onTabSelected = onTabSelected,
                    onTabDeleted = onTabDeleted,
                    listState = listState,
                    gridState = gridState,
                    carouselState = carouselState,
                    modifier = Modifier.fillMaxSize(),
                    tabsViewOption = tabsViewOption,
                    selectionMode = selectionMode,
                    selectedTabIds = selectedTabIds,
                    onTabSelectionChange = onTabSelectionChange,
                    onTabLongPressed = onTabLongPressed,
                    topPadding = topContentPadding,
                    pageHeader = pageHeader,
                )
            }
            tabsViewOption == TabsViewOption.CAROUSEL -> {
                LaunchedEffect(pageState) { pageState?.reset() }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(top = TeakChromeDefaults.ContentTopPadding),
                ) {
                    pageHeader?.invoke()
                    TabCarousel(
                        tabs = activeTabs,
                        inactiveTabs = inactiveTabs,
                        groups = groups,
                        state = carouselState,
                        selectedTabId = selectedTabId,
                        thumbnailStorage = thumbnailStorage,
                        browserIcons = browserIcons,
                        onTabSelected = onTabSelected,
                        onTabDeleted = onTabDeleted,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        draggingTabId = drag.tabId,
                        expandedGroupId = expandedGroupId,
                        tabContent = { tab, itemModifier, height -> tabContent(tab, itemModifier, height) },
                        groupContent = { group, itemModifier, height -> groupContent(group, itemModifier, height) },
                    )
                }
            }
            tabsViewOption == TabsViewOption.GRID -> {
                if (pageState != null) TrackTeakPageScroll(gridState, pageState)
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Adaptive(152.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    userScrollEnabled = drag.tabId == null,
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = topContentPadding,
                        bottom = navBarBottom + 116.dp,
                    ),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("tabs_grid"),
                ) {
                    if (pageHeader != null) {
                        item(key = "tabs_page_header", contentType = "page_header", span = { GridItemSpan(maxLineSpan) }) {
                            pageHeader()
                        }
                    }
                    groups.forEach { group ->
                        item(
                            key = "grid-group-${group.id}",
                            contentType = "group",
                            span = { GridItemSpan(if (group.id == expandedGroupId) maxLineSpan else 1) },
                        ) {
                            groupContent(group, if (animationsEnabled) Modifier.animateItem() else Modifier, null)
                        }
                    }
                    for ((prefix, section) in listOf("active" to activeTabs, "inactive" to inactiveTabs)) {
                        if (section.isNotEmpty() && (prefix == "inactive" || groups.isEmpty())) {
                            item(key = "$prefix-header", contentType = "header", span = { GridItemSpan(maxLineSpan) }) {
                                TabSectionHeader(
                                    title = stringResource(if (prefix == "active") R.string.browser_active_tabs else R.string.browser_inactive_tabs),
                                    subtitle = stringResource(R.string.browser_tab_group_count, section.size),
                                    horizontalPadding = 4.dp,
                                )
                            }
                        }
                        gridItems(section, key = { "grid-$prefix-${it.id}" }, contentType = { "tab" }) { tab ->
                            tabContent(tab, if (animationsEnabled) Modifier.animateItem() else Modifier, null)
                        }
                    }
                }
            }
            else -> {
                if (pageState != null) TrackTeakPageScroll(listState, pageState)
                LazyColumn(
                    state = listState,
                    userScrollEnabled = drag.tabId == null,
                    contentPadding = PaddingValues(top = topContentPadding, bottom = navBarBottom + 116.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("tabs_list"),
                ) {
                    if (pageHeader != null) {
                        item(key = "tabs_page_header", contentType = "page_header") {
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                pageHeader()
                            }
                        }
                    }
                    groups.forEach { group ->
                        item(key = "group-${group.id}", contentType = "group") {
                            groupContent(
                                group,
                                (if (animationsEnabled) Modifier.animateItem() else Modifier)
                                    .padding(horizontal = 16.dp, vertical = 5.dp),
                                null,
                            )
                        }
                    }
                    for ((prefix, section) in listOf("active" to activeTabs, "inactive" to inactiveTabs)) {
                        if (section.isNotEmpty() && (groups.isNotEmpty() || inactiveTabs.isNotEmpty())) {
                            item(key = "$prefix-header", contentType = "header") {
                                TabSectionHeader(
                                    title = stringResource(if (prefix == "active") R.string.browser_active_tabs else R.string.browser_inactive_tabs),
                                    subtitle = stringResource(R.string.browser_tab_group_count, section.size),
                                )
                            }
                        }
                        items(section, key = { "$prefix-${it.id}" }, contentType = { "tab" }) { tab ->
                            tabContent(tab, if (animationsEnabled) Modifier.animateItem() else Modifier, null)
                        }
                    }
                }
            }
        }
        if (drag.moving) {
            tabsById[drag.tabId]?.let { tab ->
                DraggedTabPreview(drag, tab, thumbnailStorage, viewport)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TabGroupCard(
    group: SmartTabGroup,
    selected: Boolean,
    thumbnailStorage: ThumbnailStorage,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onAddTabs: () -> Unit,
    onDelete: () -> Unit,
    isDropTarget: Boolean,
    onBoundsChanged: (Rect) -> Unit,
    modifier: Modifier = Modifier,
    previewHeight: Dp? = null,
    compact: Boolean = false,
    selectionMode: Boolean = false,
    onSelect: () -> Unit = {},
    onUngroup: () -> Unit = {},
) {
    val colors = MiuixTheme.colorScheme
    val shape = TeakContinuousCornerShape(22.dp)
    val color = group.color.toComposeColor()
    val cardHeaderHeight = if (compact) null else tabCardHeaderHeight()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tab_group:${group.id}")
            .onGloballyPositioned { onBoundsChanged(it.boundsInWindow()) }
            .semantics { this.selected = selected }
            .border(
                width = if (selected || isDropTarget) 2.dp else 0.8.dp,
                color = when {
                    isDropTarget -> color
                    selected -> colors.primary
                    else -> colors.dividerLine
                },
                shape = shape,
            )
            .clip(shape)
            .combinedClickable(onClick = onOpen, onLongClick = onSelect),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (isDropTarget) color.copy(alpha = 0.14f) else colors.surfaceContainer,
        ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (cardHeaderHeight != null) Modifier.height(cardHeaderHeight)
                    else Modifier.heightIn(min = 84.dp),
                )
                .padding(start = 12.dp),
        ) {
            if (compact) {
                TabGroupPreview(
                    group = group,
                    thumbnailStorage = thumbnailStorage,
                    modifier = Modifier
                        .width(68.dp)
                        .height(62.dp)
                        .clip(TeakContinuousCornerShape(12.dp)),
                )
            }
            GroupCount(group)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .then(if (compact) Modifier.padding(vertical = 8.dp) else Modifier),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = group.name,
                    fontSize = if (compact) 15.sp else TabCardTitleFontSize,
                    lineHeight = if (compact) TextUnit.Unspecified else TabCardTitleLineHeight,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.browser_tab_group_count, group.tabs.size),
                    fontSize = if (compact) 11.5.sp else TabCardSubtitleFontSize,
                    lineHeight = if (compact) TextUnit.Unspecified else TabCardSubtitleLineHeight,
                    color = colors.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selectionMode) {
                RadioButton(selected = selected, onClick = onSelect)
            } else {
                IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                    Icon(
                        painterResource(R.drawable.icons_close),
                        stringResource(R.string.browser_close_all_tabs),
                        tint = colors.onSurfaceVariantSummary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
        if (!compact) {
            TabGroupPreview(
                group = group,
                thumbnailStorage = thumbnailStorage,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, bottom = 6.dp)
                    .then(previewHeight?.let { Modifier.height(it) } ?: Modifier.aspectRatio(0.76f)),
            )
        }
    }
}

@Composable
internal fun TabGroupPreview(
    group: SmartTabGroup,
    thumbnailStorage: ThumbnailStorage,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val cellShape = TeakContinuousCornerShape(12.dp)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(2) { row ->
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                repeat(2) { column ->
                    val tab = group.tabs.getOrNull(row * 2 + column)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(cellShape)
                            .background(colors.surfaceVariant),
                    ) {
                        if (tab != null) {
                            TabPreview(tab, thumbnailStorage, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabSectionHeader(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    horizontalPadding: Dp = 20.dp,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.onBackgroundVariant,
        )
        Text(
            text = subtitle,
            fontSize = 12.sp,
            color = colors.onSurfaceVariantSummary,
        )
    }
}

fun TabGroupColor.toComposeColor(): Color = when (this) {
    TabGroupColor.BLUE -> Color(0xFF1976D2)
    TabGroupColor.TEAL -> Color(0xFF00897B)
    TabGroupColor.GREEN -> Color(0xFF43A047)
    TabGroupColor.ORANGE -> Color(0xFFFB8C00)
    TabGroupColor.RED -> Color(0xFFE53935)
    TabGroupColor.PURPLE -> Color(0xFF8E24AA)
}

@Composable
fun TabView(
    tabs: List<TabSessionState>,
    private: Boolean,
    selectedTabId: String?,
    thumbnailStorage: ThumbnailStorage,
    browserIcons: BrowserIcons,
    onTabSelected: (tab: TabSessionState) -> Unit,
    onTabDeleted: (tab: TabSessionState) -> Unit,
    listState: LazyListState,
    gridState: LazyGridState,
    modifier: Modifier = Modifier,
    tabsViewOption: TabsViewOption = TabsViewOption.LIST,
    selectionMode: Boolean = false,
    selectedTabIds: Set<String> = emptySet(),
    onTabSelectionChange: (String) -> Unit = {},
    onTabLongPressed: (TabSessionState) -> Unit = {},
    carouselState: LazyListState = rememberLazyListState(),
    topPadding: Dp = 12.dp,
    pageHeader: (@Composable () -> Unit)? = null,
) {
    if (tabs.isNotEmpty()) {
        when (tabsViewOption) {
            TabsViewOption.LIST -> TabList(
                tabs = tabs,
                state = listState,
                selectedTabId = selectedTabId,
                thumbnailStorage = thumbnailStorage,
                onTabSelected = onTabSelected,
                onTabDeleted = onTabDeleted,
                modifier = modifier,
                selectionMode = selectionMode,
                selectedTabIds = selectedTabIds,
                onTabSelectionChange = onTabSelectionChange,
                onTabLongPressed = onTabLongPressed,
                topPadding = topPadding,
                header = pageHeader?.let { hdr ->
                    { Box(Modifier.padding(horizontal = 16.dp)) { hdr() } }
                },
            )
            TabsViewOption.GRID -> TabGrid(
                tabs = tabs,
                state = gridState,
                selectedTabId = selectedTabId,
                thumbnailStorage = thumbnailStorage,
                browserIcons = browserIcons,
                onTabSelected = onTabSelected,
                onTabDeleted = onTabDeleted,
                modifier = modifier,
                selectionMode = selectionMode,
                selectedTabIds = selectedTabIds,
                onTabSelectionChange = onTabSelectionChange,
                onTabLongPressed = onTabLongPressed,
                topPadding = topPadding,
                header = pageHeader,
            )
            TabsViewOption.CAROUSEL -> {
                Column(
                    modifier = modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(top = TeakChromeDefaults.ContentTopPadding),
                ) {
                    pageHeader?.invoke()
                    TabCarousel(
                        tabs = tabs,
                        state = carouselState,
                        selectedTabId = selectedTabId,
                        thumbnailStorage = thumbnailStorage,
                        browserIcons = browserIcons,
                        onTabSelected = onTabSelected,
                        onTabDeleted = onTabDeleted,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        selectionMode = selectionMode,
                        selectedTabIds = selectedTabIds,
                        onTabLongPressed = onTabLongPressed,
                    )
                }
            }
            TabsViewOption.UNRECOGNIZED -> {}
        }
    } else {
        EmptyTabsPlaceholder(private)
    }
}

@Composable
private fun EmptyTabsPlaceholder(private: Boolean) {
    EmptyPagePlaceholder(
        icon = if (private) R.drawable.icons_privacy_mask else R.drawable.icons_tab_smiley,
        title = stringResource(id = if (private) R.string.browser_tabs_empty_title_private else R.string.browser_tabs_empty_title),
        subtitle = stringResource(id = if (private) R.string.browser_tabs_empty_subtitle_private else R.string.browser_tabs_empty_subtitle),
    )
}
