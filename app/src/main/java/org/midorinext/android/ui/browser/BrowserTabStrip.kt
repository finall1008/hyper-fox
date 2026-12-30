package org.midorinext.android.ui.browser

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.material.GlassSurfaceRole
import com.aritxonly.teak.common.material.LocalTeakMaterialSpec
import com.aritxonly.teak.common.material.TeakGlassIconButton
import com.aritxonly.teak.common.material.TeakGlassRecipes
import com.aritxonly.teak.common.material.TeakGlassSurface
import com.aritxonly.teak.common.material.teakGlassControlShadow
import com.kyant.shapes.Capsule
import mozilla.components.browser.icons.BrowserIcons
import mozilla.components.browser.icons.compose.Loader
import mozilla.components.browser.icons.compose.Placeholder
import mozilla.components.browser.icons.compose.WithIcon
import mozilla.components.browser.state.state.TabSessionState
import org.midorinext.android.R
import org.midorinext.android.ext.toCleanHost
import org.midorinext.android.newtab.isNativeHomeUrl
import org.midorinext.android.preferences.app.AppPreferences
import org.midorinext.android.preferences.app.ToolbarPosition
import org.midorinext.android.ui.browser.toolbar.displayToolbarHeight
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal const val TABLET_SMALLEST_WIDTH_DP = 600
internal const val TABLET_MIN_WINDOW_WIDTH_DP = 520f

internal val DockedTabStripSpacing = 6.dp
private val StandaloneTabStripVerticalPadding = 8.dp

internal enum class TabStripPlacement {
    NONE,
    ABOVE_FLOATING_TOOLBAR,
    ABOVE_TOP_TOOLBAR,
    TOP_OVERLAY,
}

internal fun isTabletBrowserLayout(
    smallestScreenWidthDp: Int,
    windowWidthDp: Float,
): Boolean = smallestScreenWidthDp >= TABLET_SMALLEST_WIDTH_DP &&
    windowWidthDp >= TABLET_MIN_WINDOW_WIDTH_DP

@Composable
internal fun isTabletBrowserLayout(): Boolean {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current.density
    val windowWidthPx = LocalWindowInfo.current.containerSize.width
    val windowWidthDp = if (windowWidthPx > 0 && density > 0f) {
        windowWidthPx / density
    } else {
        configuration.screenWidthDp.toFloat()
    }
    return isTabletBrowserLayout(
        smallestScreenWidthDp = configuration.smallestScreenWidthDp,
        windowWidthDp = windowWidthDp,
    )
}

internal fun shouldShowTabStrip(
    preferences: AppPreferences,
    isTablet: Boolean,
): Boolean = if (preferences.tabStripPreferenceCustomized) {
    preferences.showTabStrip
} else {
    preferences.showTabStrip || isTablet
}

internal fun resolveTabStripPlacement(
    showTabStrip: Boolean,
    isTablet: Boolean,
    toolbarPosition: ToolbarPosition,
    isFullScreen: Boolean,
    toolbarHasFocus: Boolean,
): TabStripPlacement {
    if (!showTabStrip || isFullScreen || toolbarHasFocus) return TabStripPlacement.NONE
    return when {
        isTablet -> TabStripPlacement.ABOVE_FLOATING_TOOLBAR
        toolbarPosition == ToolbarPosition.TOP -> TabStripPlacement.ABOVE_TOP_TOOLBAR
        else -> TabStripPlacement.TOP_OVERLAY
    }
}

internal fun tabStripRowHeight(
    compact: Boolean,
    dockedToToolbar: Boolean,
): Dp = when {
    dockedToToolbar -> if (compact) 36.dp else 40.dp
    else -> if (compact) 40.dp else 44.dp
}

internal fun totalFloatingToolbarHeight(
    compact: Boolean,
    hasAttachedTabStrip: Boolean,
    dockedToToolbar: Boolean,
): Dp {
    val barHeight = displayToolbarHeight(compact)
    if (!hasAttachedTabStrip) return barHeight
    val stripHeight = tabStripRowHeight(compact, dockedToToolbar)
    val verticalGap = if (dockedToToolbar) DockedTabStripSpacing else StandaloneTabStripVerticalPadding
    return barHeight + verticalGap + stripHeight
}

internal fun tabStripDisplayTitle(
    url: String,
    title: String,
    isPrivate: Boolean,
    newTabLabel: String,
    privateNewTabLabel: String,
): String {
    if (isNativeHomeUrl(url) || url.equals("about:blank", ignoreCase = true) ||
        url.equals("about:privatebrowsing", ignoreCase = true)
    ) {
        return if (isPrivate) privateNewTabLabel else newTabLabel
    }
    if (title.isNotBlank()) return title
    val cleanHost = url.toCleanHost()
    if (cleanHost.isNotBlank()) return cleanHost
    return url.ifBlank { if (isPrivate) privateNewTabLabel else newTabLabel }
}

@Composable
fun BrowserTabStrip(
    tabs: List<TabSessionState>,
    selectedTabId: String?,
    browserIcons: BrowserIcons,
    onTabSelected: (String) -> Unit,
    onTabClosed: (String) -> Unit,
    onNewTab: () -> Unit,
    compact: Boolean = false,
    dockedToToolbar: Boolean = false,
    showNewTabButton: Boolean = !dockedToToolbar,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val tabIds = tabs.map { it.id }
    LaunchedEffect(selectedTabId, tabIds, compact, dockedToToolbar) {
        val selectedIndex = tabs.indexOfFirst { it.id == selectedTabId }
        if (selectedIndex < 0) return@LaunchedEffect
        val layoutInfo = listState.layoutInfo
        val visibleItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == selectedIndex }
        val isFullyVisible = visibleItem != null &&
            visibleItem.offset >= layoutInfo.viewportStartOffset &&
            visibleItem.offset + visibleItem.size <= layoutInfo.viewportEndOffset
        if (!isFullyVisible) {
            listState.animateScrollToItem(selectedIndex)
        }
    }

    val colors = MiuixTheme.colorScheme
    val isDark = MaterialTheme.colorScheme.onSurface.luminance() > 0.5f
    val fineTuning = LocalTeakMaterialSpec.current.fineTuning
    val tabGlassRecipe = remember(fineTuning) {
        TeakGlassRecipes.floatingNavigation(fineTuning).copy(surfaceRole = GlassSurfaceRole.Control)
    }
    val stripHeight = tabStripRowHeight(compact, dockedToToolbar)
    val tabWidth = if (compact) 140.dp else 172.dp
    val capsuleShape = Capsule()
    val newTabLabel = stringResource(R.string.browser_new_tab)
    val privateNewTabLabel = stringResource(R.string.browser_new_tab_private)
    val closeTabLabel = stringResource(R.string.tab_tray_close_tab)

    @Composable
    fun TabPillsRow(
        rowModifier: Modifier,
        contentPadding: PaddingValues,
    ) {
        LazyRow(
            state = listState,
            modifier = rowModifier.height(stripHeight),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            items(tabs, key = { it.id }) { tab ->
                val isSelected = tab.id == selectedTabId
                Box(
                    modifier = Modifier
                        .width(tabWidth)
                        .height(stripHeight)
                        .teakGlassControlShadow(capsuleShape),
                ) {
                    TeakGlassSurface(
                        modifier = Modifier.fillMaxSize(),
                        shape = capsuleShape,
                        recipe = tabGlassRecipe,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (isSelected) {
                                        Modifier
                                            .background(colors.primary.copy(alpha = if (isDark) 0.16f else 0.11f))
                                            .border(
                                                width = 0.9.dp,
                                                color = colors.primary.copy(alpha = if (isDark) 0.46f else 0.36f),
                                                shape = capsuleShape,
                                            )
                                    } else {
                                        Modifier
                                    },
                                )
                                .clickable(role = Role.Tab) { onTabSelected(tab.id) }
                                .semantics { selected = isSelected },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 12.dp, end = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                                    when {
                                        tab.content.private && (tab.content.url.isBlank() || isNativeHomeUrl(tab.content.url)) -> {
                                            Icon(
                                                painter = painterResource(R.drawable.icons_privacy_mask),
                                                contentDescription = null,
                                                tint = colors.primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        isNativeHomeUrl(tab.content.url) -> {
                                            Icon(
                                                painter = painterResource(R.drawable.icons_home),
                                                contentDescription = null,
                                                tint = if (isSelected) colors.primary else colors.onSurfaceVariantSummary,
                                                modifier = Modifier.size(15.dp),
                                            )
                                        }
                                        tab.content.icon != null -> {
                                            Image(
                                                bitmap = tab.content.icon!!.asImageBitmap(),
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                        else -> {
                                            browserIcons.Loader(url = tab.content.url, isPrivate = tab.content.private) {
                                                WithIcon { icon ->
                                                    Image(painter = icon.painter, contentDescription = null)
                                                }
                                                Placeholder {
                                                    Icon(
                                                        painter = painterResource(R.drawable.icons_internet),
                                                        contentDescription = null,
                                                        tint = colors.onSurfaceVariantSummary,
                                                        modifier = Modifier.size(15.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Text(
                                    text = tabStripDisplayTitle(
                                        url = tab.content.url,
                                        title = tab.content.title,
                                        isPrivate = tab.content.private,
                                        newTabLabel = newTabLabel,
                                        privateNewTabLabel = privateNewTabLabel,
                                    ),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = if (compact) 12.5.sp else 13.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) colors.onSurface else colors.onSurfaceVariantSummary,
                                )

                                Box(
                                    modifier = Modifier
                                        .size(if (compact) 24.dp else 26.dp)
                                        .clip(CircleShape)
                                        .clickable(
                                            role = Role.Button,
                                            onClickLabel = closeTabLabel,
                                        ) {
                                            onTabClosed(tab.id)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.icons_close),
                                        contentDescription = null,
                                        tint = if (isSelected) {
                                            colors.onSurfaceVariantSummary
                                        } else {
                                            colors.onSurfaceVariantSummary.copy(alpha = 0.72f)
                                        },
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewTabButton) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
                .testTag("browser_tab_strip"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TabPillsRow(
                rowModifier = Modifier.weight(1f),
                contentPadding = PaddingValues(0.dp),
            )
            TeakGlassIconButton(
                onClick = onNewTab,
                size = stripHeight,
            ) {
                Icon(
                    painter = painterResource(R.drawable.icons_add_tab),
                    contentDescription = newTabLabel,
                    tint = colors.onSurface,
                    modifier = Modifier.size(if (compact) 18.dp else 19.dp),
                )
            }
        }
    } else {
        TabPillsRow(
            rowModifier = modifier
                .fillMaxWidth()
                .padding(bottom = if (dockedToToolbar) DockedTabStripSpacing else 4.dp)
                .testTag("browser_tab_strip"),
            contentPadding = PaddingValues(horizontal = 12.dp),
        )
    }
}
