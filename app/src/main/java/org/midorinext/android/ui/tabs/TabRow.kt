package org.midorinext.android.ui.tabs

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import mozilla.components.browser.state.state.TabSessionState
import mozilla.components.browser.thumbnails.storage.ThumbnailStorage
import org.midorinext.android.R
import org.midorinext.android.ext.toCleanHost
import org.midorinext.android.newtab.isNativeHomeUrl
import org.midorinext.android.ui.animation.reduceMotionRequested
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val TabRowShape = TeakContinuousCornerShape(22.dp)
private val TabRowThumbShape = TeakContinuousCornerShape(14.dp)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TabRow(
    tab: TabSessionState,
    selected: Boolean,
    thumbnailStorage: ThumbnailStorage,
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
    onDragStarted: (TabSessionState) -> Unit = {},
    onDragPositionChanged: (Offset) -> Unit = {},
    onDragFinished: () -> Unit = {},
    onDragCancelled: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val isPrivateBrowsingHome = tab.content.private && (tab.content.url.isBlank() || isNativeHomeUrl(tab.content.url))
    val isNativeHome = isNativeHomeUrl(tab.content.url)
    val domain = remember(tab.content.url) { tab.content.url.toCleanHost() }
    val highlighted = if (selectionMode) isSelectedForGrouping else selected
    val animationsEnabled = !reduceMotionRequested()
    val dismissal = rememberTabDismissal(tab.id) { onDeleted(tab) }
    val surfaceColor by animateColorAsState(
        targetValue = if (highlighted) colors.surfaceContainerHigh else colors.surfaceContainer,
        animationSpec = tween(if (animationsEnabled) 140 else 0),
        label = "tab row surface",
    )
    val borderColor by animateColorAsState(
        targetValue = if (highlighted) colors.primary else colors.dividerLine,
        animationSpec = tween(if (animationsEnabled) 140 else 0),
        label = "tab row outline",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .testTag("tab_row:${tab.id}")
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .heightIn(min = 84.dp)
            .graphicsLayer {
                val progress = dismissal.progress.value
                val offset = dismissal.dragOffset
                translationX = offset + if (animationsEnabled) {
                    ((if (offset < 0) -size.width else size.width) - offset) * progress
                } else 0f
                alpha = (1f - progress) * if (isBeingDragged) 0f else 1f
            }
            .tabSwipeToDismiss(dismissal, enabled = !selectionMode && !isBeingDragged && !dismissal.requested)
            .semantics { this.selected = highlighted }
            .border(
                width = if (highlighted) 2.dp else 0.8.dp,
                color = borderColor,
                shape = TabRowShape,
            )
            .clip(TabRowShape)
            .background(surfaceColor)
            .then(
                if (dragEnabled) {
                    Modifier.clickable(enabled = !dismissal.requested, onClick = { onSelected(tab) })
                } else {
                    Modifier.combinedClickable(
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
            ),
    ) {
        Box(
            modifier = Modifier
                .padding(start = 10.dp, top = 8.dp, bottom = 8.dp)
                .width(56.dp)
                .height(64.dp)
                .clip(TabRowThumbShape)
                .background(colors.surfaceVariant),
        ) {
            TabPreview(tab, thumbnailStorage, Modifier.fillMaxSize())
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp),
        ) {
            Text(
                text = when {
                    isPrivateBrowsingHome -> stringResource(id = R.string.browser_new_tab_private)
                    isNativeHome -> stringResource(R.string.browser_new_tab)
                    else -> tab.content.title.ifBlank { domain }
                },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                fontSize = 15.sp,
                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                color = colors.onSurface,
            )
            if (domain.isNotBlank()) {
                Text(
                    text = domain,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = 12.5.sp,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }

        if (selectionMode) {
            Checkbox(
                checked = isSelectedForGrouping,
                onCheckedChange = { onSelected(tab) },
                modifier = Modifier.padding(end = 6.dp),
            )
        } else if (groupId != null) {
            IconButton(
                onClick = { onRemoveFromGroup(groupId, tab.id) },
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.icons_folder),
                    contentDescription = stringResource(R.string.browser_remove_tab_from_group),
                    tint = colors.onSurfaceVariantSummary,
                    modifier = Modifier.size(19.dp),
                )
            }
        } else {
            IconButton(
                onClick = dismissal::dismiss,
                enabled = !dismissal.requested,
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.icons_close),
                    contentDescription = stringResource(R.string.tab_tray_close_tab),
                    tint = colors.onSurfaceVariantSummary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
