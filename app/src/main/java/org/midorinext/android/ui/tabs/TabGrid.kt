package org.midorinext.android.ui.tabs

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import mozilla.components.browser.icons.BrowserIcons
import mozilla.components.browser.icons.compose.Loader
import mozilla.components.browser.icons.compose.Placeholder
import mozilla.components.browser.icons.compose.WithIcon
import mozilla.components.browser.state.state.TabSessionState
import mozilla.components.browser.thumbnails.storage.ThumbnailStorage
import org.midorinext.android.R
import org.midorinext.android.ext.toCleanHost
import org.midorinext.android.newtab.isNativeHomeUrl
import org.midorinext.android.ui.animation.reduceMotionRequested
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val TabCardShape = TeakContinuousCornerShape(22.dp)
private val TabPreviewShape = TeakContinuousCornerShape(16.dp)
internal val TabCardHeaderMinHeight = 52.dp
internal val TabCardHeaderVerticalPadding = 7.dp
internal val TabCardTitleFontSize = 13.sp
internal val TabCardTitleLineHeight = 18.sp
internal val TabCardSubtitleFontSize = 11.sp
internal val TabCardSubtitleLineHeight = 15.sp

internal fun computeTabCardHeaderHeight(
    density: Density,
    minHeight: Dp = TabCardHeaderMinHeight,
    titleLineHeight: TextUnit = TabCardTitleLineHeight,
    subtitleLineHeight: TextUnit = TabCardSubtitleLineHeight,
    verticalPadding: Dp = TabCardHeaderVerticalPadding,
): Dp = with(density) {
    maxOf(
        minHeight,
        titleLineHeight.toDp() + subtitleLineHeight.toDp() + verticalPadding * 2,
    )
}

@Composable
internal fun tabCardHeaderHeight(): Dp = computeTabCardHeaderHeight(LocalDensity.current)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TabGrid(
    tabs: List<TabSessionState>,
    state: LazyGridState,
    selectedTabId: String?,
    thumbnailStorage: ThumbnailStorage,
    browserIcons: BrowserIcons,
    onTabSelected: (tab: TabSessionState) -> Unit,
    onTabDeleted: (tab: TabSessionState) -> Unit,
    modifier: Modifier = Modifier,
    selectionMode: Boolean = false,
    selectedTabIds: Set<String> = emptySet(),
    onTabSelectionChange: (String) -> Unit = {},
    onTabLongPressed: (TabSessionState) -> Unit = {},
    topPadding: Dp = 12.dp,
    header: (@Composable () -> Unit)? = null,
) {
    val animationsEnabled = !reduceMotionRequested()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyVerticalGrid(
        state = state,
        columns = GridCells.Adaptive(minSize = 152.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = topPadding,
            bottom = navBarBottom + 116.dp,
        ),
        modifier = modifier
            .testTag("tabs_grid")
            .fillMaxWidth(),
    ) {
        if (header != null) {
            item(key = "tabs_page_header", contentType = "page_header", span = { GridItemSpan(maxLineSpan) }) {
                header()
            }
        }
        items(
            items = tabs,
            key = { it.id },
            contentType = { "tab" },
        ) { tab ->
            TabCard(
                tab = tab,
                selected = tab.id == selectedTabId,
                thumbnailStorage = thumbnailStorage,
                browserIcons = browserIcons,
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TabCard(
    tab: TabSessionState,
    selected: Boolean,
    thumbnailStorage: ThumbnailStorage,
    browserIcons: BrowserIcons,
    onSelected: (tab: TabSessionState) -> Unit,
    onDeleted: (tab: TabSessionState) -> Unit,
    selectionMode: Boolean = false,
    isSelectedForGrouping: Boolean = false,
    groupId: String? = null,
    onRemoveFromGroup: (String, String) -> Unit = { _, _ -> },
    onLongPressed: (TabSessionState) -> Unit = {},
    dragEnabled: Boolean = false,
    dragGestureAtParent: Boolean = false,
    isBeingDragged: Boolean = false,
    isDropTarget: Boolean = false,
    onDragStarted: (TabSessionState) -> Unit = {},
    onDragPositionChanged: (Offset) -> Unit = {},
    onDragFinished: () -> Unit = {},
    onDragCancelled: () -> Unit = {},
    previewHeight: Dp? = null,
    dismissVertically: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val dismissal = rememberTabDismissal(tab.id) { onDeleted(tab) }
    val animationsEnabled = !reduceMotionRequested()
    val interactionSource = remember(tab.id) { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.975f else 1f,
        animationSpec = if (animationsEnabled) tween(100) else snap(),
        label = "tab press",
    )
    val isPrivateBrowsingHome = tab.content.private && (tab.content.url.isBlank() || isNativeHomeUrl(tab.content.url))
    val isNativeHome = isNativeHomeUrl(tab.content.url)
    val domain = remember(tab.content.url) { tab.content.url.toCleanHost() }
    val title = when {
        isPrivateBrowsingHome -> stringResource(R.string.browser_new_tab_private)
        isNativeHome -> stringResource(R.string.browser_new_tab)
        else -> tab.content.title.ifBlank { domain }
    }
    val headerHeight = tabCardHeaderHeight()
    val highlighted = if (selectionMode) isSelectedForGrouping else selected
    val surfaceColor by animateColorAsState(
        targetValue = if (highlighted) colors.surfaceContainerHigh else colors.surfaceContainer,
        animationSpec = tween(if (animationsEnabled) 140 else 0),
        label = "tab surface",
    )
    val borderColor by animateColorAsState(
        targetValue = if (highlighted || isDropTarget) colors.primary else colors.dividerLine,
        animationSpec = tween(if (animationsEnabled) 140 else 0),
        label = "tab outline",
    )

    Column(
        modifier = modifier
            .testTag("tab_card:${tab.id}")
            .fillMaxWidth()
            .graphicsLayer {
                val progress = dismissal.progress.value
                scaleX = pressScale * (if (isDropTarget) 0.94f else 1f) * (1f - 0.06f * progress)
                scaleY = scaleX
                val offset = dismissal.dragOffset
                if (dismissVertically) {
                    translationY = offset + if (animationsEnabled) (-size.height - offset) * progress else 0f
                } else {
                    translationX = offset + if (animationsEnabled) {
                        ((if (offset < 0) -size.width else size.width) - offset) * progress
                    } else 0f
                }
                alpha = (1f - progress) * if (isBeingDragged) 0f else 1f
            }
            .tabSwipeToDismiss(
                dismissal,
                enabled = !selectionMode && !isBeingDragged && !dismissal.requested,
                vertical = dismissVertically,
            )
            .semantics { this.selected = highlighted }
            .border(
                width = if (highlighted || isDropTarget) 2.dp else 0.8.dp,
                color = borderColor,
                shape = TabCardShape,
            )
            .clip(TabCardShape)
            .then(
                if (dragEnabled) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        enabled = !dismissal.requested,
                        onClick = { onSelected(tab) },
                    )
                } else {
                    Modifier.combinedClickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        enabled = !dismissal.requested,
                        onClick = { onSelected(tab) },
                        onLongClick = { onLongPressed(tab) },
                    )
                },
            )
            .then(
                if (dragEnabled && !dragGestureAtParent) {
                    Modifier.tabDragGestures(
                        id = tab.id,
                        onStart = { onDragStarted(tab) },
                        onPosition = onDragPositionChanged,
                        onEnd = onDragFinished,
                        onCancel = onDragCancelled,
                    )
                } else {
                    Modifier
                },
            )
            .background(surfaceColor),
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(headerHeight),
            ) {
                Box(
                    modifier = Modifier
                        .padding(start = 12.dp)
                        .size(18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        isPrivateBrowsingHome -> {
                            Icon(
                                painterResource(R.drawable.icons_privacy_mask),
                                null,
                                tint = colors.primary,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                        isNativeHome -> {
                            Icon(
                                painterResource(R.drawable.icons_home),
                                null,
                                tint = colors.primary,
                                modifier = Modifier.size(17.dp),
                            )
                        }
                        else -> {
                            tab.content.icon?.let {
                                Image(bitmap = it.asImageBitmap(), contentDescription = null)
                            } ?: browserIcons.Loader(url = tab.content.url, isPrivate = tab.content.private) {
                                WithIcon {
                                    Image(painter = it.painter, contentDescription = null)
                                }
                                Placeholder {
                                    Icon(
                                        painter = painterResource(id = R.drawable.icons_internet),
                                        contentDescription = null,
                                        tint = colors.onSurfaceVariantSummary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = title,
                        fontSize = TabCardTitleFontSize,
                        lineHeight = TabCardTitleLineHeight,
                        fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (domain.isNotBlank()) {
                        Text(
                            text = domain,
                            fontSize = TabCardSubtitleFontSize,
                            lineHeight = TabCardSubtitleLineHeight,
                            color = colors.onSurfaceVariantSummary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (selectionMode) {
                    RadioButton(selected = isSelectedForGrouping, onClick = { onSelected(tab) })
                } else if (groupId != null) {
                    IconButton(
                        onClick = { onRemoveFromGroup(groupId, tab.id) },
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            painterResource(id = R.drawable.icons_folder),
                            contentDescription = stringResource(R.string.browser_remove_tab_from_group),
                            tint = colors.onSurfaceVariantSummary,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                } else {
                    IconButton(
                        onClick = dismissal::dismiss,
                        enabled = !dismissal.requested,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            painterResource(id = R.drawable.icons_close),
                            contentDescription = stringResource(R.string.tab_tray_close_tab),
                            tint = colors.onSurfaceVariantSummary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp, start = 6.dp, end = 6.dp)
                    .then(previewHeight?.let { Modifier.height(it) } ?: Modifier.aspectRatio(0.76f))
                    .clip(TabPreviewShape)
                    .background(colors.background),
                propagateMinConstraints = true,
            ) {
                TabPreview(tab, thumbnailStorage, Modifier.fillMaxSize())
            }
        }
    }
}
