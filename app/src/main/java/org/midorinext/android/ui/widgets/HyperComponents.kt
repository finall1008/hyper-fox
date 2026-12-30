package org.midorinext.android.ui.widgets

import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon as MaterialIcon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.chrome.TeakChromeDefaults
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import com.aritxonly.teak.common.chrome.TeakLargeTitle
import com.aritxonly.teak.common.chrome.TeakPageScaffold
import com.aritxonly.teak.common.chrome.TeakPageScrollState
import com.aritxonly.teak.common.chrome.TrackTeakPageScroll
import com.aritxonly.teak.common.chrome.rememberTeakPageScrollState
import com.aritxonly.teak.common.modal.TeakAnchoredGlassMenu
import mozilla.components.browser.icons.BrowserIcons
import org.midorinext.android.R
import org.midorinext.android.ui.theme.HyperDanger
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.InputField
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.Search
import top.yukonga.miuix.kmp.icon.basic.SearchCleanup
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

val HyperCardShape: Shape = TeakContinuousCornerShape(22.dp)
val HyperIconBadgeShape: Shape = TeakContinuousCornerShape(12.dp)

@Composable
fun rememberHyperBackAction(fallback: (() -> Unit)? = null): () -> Unit {
    val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    return remember(dispatcher, fallback) {
        {
            if (fallback != null) {
                fallback()
            } else {
                dispatcher?.onBackPressed()
            }
        }
    }
}

@Composable
fun HyperCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    insideMargin: PaddingValues = PaddingValues(16.dp),
    horizontalMargin: Dp = TeakChromeDefaults.ContentHorizontalPadding,
    cornerRadius: Dp = 22.dp,
    containerColor: Color? = null,
    content: @Composable () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val cardModifier = modifier
        .fillMaxWidth()
        .padding(horizontal = horizontalMargin)
    val resolvedColor = containerColor ?: colors.surfaceContainer
    if (onClick != null) {
        Card(
            modifier = cardModifier,
            cornerRadius = cornerRadius,
            insideMargin = insideMargin,
            colors = CardDefaults.defaultColors(color = resolvedColor),
            pressFeedbackType = PressFeedbackType.Sink,
            showIndication = true,
            onClick = onClick,
        ) {
            content()
        }
    } else {
        Card(
            modifier = cardModifier,
            cornerRadius = cornerRadius,
            insideMargin = insideMargin,
            colors = CardDefaults.defaultColors(color = resolvedColor),
        ) {
            content()
        }
    }
}

@Composable
fun HyperGroupedCard(
    modifier: Modifier = Modifier,
    horizontalMargin: Dp = TeakChromeDefaults.ContentHorizontalPadding,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalMargin)
            .clip(HyperCardShape)
            .background(colors.surfaceContainer),
        content = content,
    )
}

@Composable
fun HyperListPage(
    title: String,
    onBack: (() -> Unit)?,
    subtitle: String? = null,
    listState: LazyListState = rememberLazyListState(),
    pageState: TeakPageScrollState = rememberTeakPageScrollState(),
    actions: @Composable RowScope.() -> Unit = {},
    topBarCenter: @Composable BoxScope.() -> Unit = {},
    showTitle: Boolean = true,
    bottomPadding: Dp = TeakChromeDefaults.ContentBottomPadding,
    verticalSpacing: Dp = 0.dp,
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    TeakPageScaffold(
        title = title,
        onBack = onBack ?: {},
        showBackButton = onBack != null,
        pageState = pageState,
        topBarCenter = topBarCenter,
        topBarActions = actions,
        modifier = modifier,
        overlay = overlay,
    ) {
        TrackTeakPageScroll(listState, pageState)
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
            contentPadding = PaddingValues(
                top = statusTop + TeakChromeDefaults.ContentTopPadding,
                bottom = navBottom + bottomPadding,
            ),
        ) {
            if (showTitle) {
                item(key = "hyper_page_title") {
                    TeakLargeTitle(
                        title = title,
                        subtitle = subtitle,
                        pageState = pageState,
                        modifier = Modifier.padding(horizontal = TeakChromeDefaults.ContentHorizontalPadding),
                    )
                }
            }
            content()
        }
    }
}

@Composable
fun HyperGridPage(
    title: String,
    onBack: (() -> Unit)?,
    subtitle: String? = null,
    gridState: LazyGridState = rememberLazyGridState(),
    pageState: TeakPageScrollState = rememberTeakPageScrollState(),
    columns: GridCells = GridCells.Adaptive(156.dp),
    actions: @Composable RowScope.() -> Unit = {},
    topBarCenter: @Composable BoxScope.() -> Unit = {},
    showTitle: Boolean = true,
    bottomPadding: Dp = TeakChromeDefaults.ContentBottomPadding,
    modifier: Modifier = Modifier,
    overlay: @Composable BoxScope.() -> Unit = {},
    content: LazyGridScope.() -> Unit,
) {
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    TeakPageScaffold(
        title = title,
        onBack = onBack ?: {},
        showBackButton = onBack != null,
        pageState = pageState,
        topBarCenter = topBarCenter,
        topBarActions = actions,
        modifier = modifier,
        overlay = overlay,
    ) {
        TrackTeakPageScroll(gridState, pageState)
        LazyVerticalGrid(
            state = gridState,
            columns = columns,
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(
                start = TeakChromeDefaults.ContentHorizontalPadding,
                end = TeakChromeDefaults.ContentHorizontalPadding,
                top = statusTop + TeakChromeDefaults.ContentTopPadding,
                bottom = navBottom + bottomPadding,
            ),
        ) {
            if (showTitle) {
                item(key = "hyper_grid_title", span = { GridItemSpan(maxLineSpan) }) {
                    TeakLargeTitle(
                        title = title,
                        subtitle = subtitle,
                        pageState = pageState,
                    )
                }
            }
            content()
        }
    }
}

data class HyperMenuAction(
    val label: String,
    @DrawableRes val icon: Int? = null,
    val checked: Boolean = false,
    val danger: Boolean = false,
    val onClick: () -> Unit,
)

@Composable
fun HyperAnchoredMenu(
    items: () -> List<HyperMenuAction>,
    modifier: Modifier = Modifier,
    minWidth: Dp = 196.dp,
    anchor: @Composable (open: () -> Unit) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    var anchorRect by remember { mutableStateOf(Rect.Zero) }
    Box(
        modifier = modifier.onGloballyPositioned { anchorRect = it.boundsInWindow() },
    ) {
        anchor { open = true }
    }
    TeakAnchoredGlassMenu(
        visible = open,
        onDismiss = { open = false },
        anchorInWindow = anchorRect,
        minWidth = minWidth,
    ) {
        items().forEach { item ->
            HyperAnchoredMenuRow(
                item = item,
                onClick = {
                    open = false
                    item.onClick()
                },
            )
        }
    }
}

@Composable
private fun HyperAnchoredMenuRow(
    item: HyperMenuAction,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val fg = when {
        item.danger -> HyperDanger
        item.checked -> colors.primary
        else -> colors.onSurface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (item.icon != null) {
            MaterialIcon(
                painter = painterResource(item.icon),
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(19.dp),
            )
            Spacer(Modifier.width(12.dp))
        }
        Text(
            text = item.label,
            color = fg,
            fontSize = 15.sp,
            fontWeight = if (item.checked) FontWeight.Medium else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (item.checked) {
            Spacer(Modifier.width(8.dp))
            MaterialIcon(
                painter = painterResource(R.drawable.icons_check),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
fun HyperSiteCardRow(
    title: String?,
    url: String? = null,
    browserIcons: BrowserIcons? = null,
    @DrawableRes leadingIcon: Int? = null,
    leadingTint: Color? = null,
    leadingBackground: Color? = null,
    subtitle: String? = null,
    onClick: () -> Unit,
    menuItems: (() -> List<HyperMenuAction>)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val displayTitle = title?.takeIf { it.isNotBlank() } ?: url.orEmpty()
    val displaySubtitle = subtitle ?: url?.takeIf { it.isNotBlank() && it != displayTitle }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 16.dp, end = if (menuItems != null || trailing != null) 8.dp else 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(HyperIconBadgeShape)
                .background(leadingBackground ?: colors.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            when {
                leadingIcon != null -> {
                    MaterialIcon(
                        painter = painterResource(leadingIcon),
                        contentDescription = null,
                        tint = leadingTint ?: colors.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                browserIcons != null && !url.isNullOrBlank() -> {
                    UrlIcon(
                        browserIcons = browserIcons,
                        url = url,
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(6.dp)),
                    )
                }
                else -> {
                    MaterialIcon(
                        painter = painterResource(R.drawable.icons_internet),
                        contentDescription = null,
                        tint = colors.onSurfaceVariantSummary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        Spacer(Modifier.width(12.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = displayTitle,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!displaySubtitle.isNullOrBlank()) {
                Text(
                    text = displaySubtitle,
                    fontSize = 12.5.sp,
                    color = colors.onBackgroundVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (trailing != null) {
            trailing()
        } else if (menuItems != null) {
            HyperAnchoredMenu(items = menuItems) { open ->
                IconButton(
                    onClick = open,
                    minWidth = 36.dp,
                    minHeight = 36.dp,
                ) {
                    MaterialIcon(
                        painter = painterResource(R.drawable.icons_more_vertical),
                        contentDescription = stringResource(R.string.hyperfox_more_options),
                        tint = colors.onBackgroundVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun HyperSearchInput(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit = {},
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    InputField(
        query = query,
        onQueryChange = onQueryChange,
        onSearch = { onSearch() },
        expanded = false,
        onExpandedChange = {},
        label = placeholder,
        color = colors.surfaceContainer,
        leadingIcon = {
            Icon(
                imageVector = MiuixIcons.Basic.Search,
                contentDescription = null,
                tint = colors.onSurfaceVariantSummary,
                modifier = Modifier
                    .padding(start = 14.dp, end = 8.dp)
                    .size(18.dp),
            )
        },
        trailingIcon = if (query.isNotEmpty()) {
            {
                IconButton(
                    onClick = { onQueryChange("") },
                    minHeight = 36.dp,
                    minWidth = 36.dp,
                ) {
                    Icon(
                        imageVector = MiuixIcons.Basic.SearchCleanup,
                        contentDescription = stringResource(R.string.hyperfox_clear_search),
                        tint = colors.onSurfaceVariantSummary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        } else {
            null
        },
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun HyperPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @DrawableRes leadingIcon: Int? = null,
    containerColor: Color? = null,
    contentColor: Color? = null,
) {
    val colors = MiuixTheme.colorScheme
    val bg = containerColor ?: colors.primary
    val fg = contentColor ?: colors.onPrimary
    val resolvedFg = if (enabled) fg else fg.copy(alpha = 0.7f)
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.buttonColorsPrimary(
            color = bg,
            disabledColor = bg.copy(alpha = 0.42f),
            contentColor = fg,
            disabledContentColor = fg.copy(alpha = 0.7f),
        ),
    ) {
        if (leadingIcon != null) {
            MaterialIcon(
                painter = painterResource(leadingIcon),
                contentDescription = null,
                tint = resolvedFg,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            color = resolvedFg,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun HyperSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @DrawableRes leadingIcon: Int? = null,
    tint: Color? = null,
) {
    val colors = MiuixTheme.colorScheme
    val fg = tint ?: colors.onSurface
    val resolvedFg = if (enabled) fg else colors.disabledOnSurface
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            color = colors.surfaceVariant,
            disabledColor = colors.surfaceVariant.copy(alpha = 0.55f),
            contentColor = fg,
            disabledContentColor = colors.disabledOnSurface,
        ),
    ) {
        if (leadingIcon != null) {
            MaterialIcon(
                painter = painterResource(leadingIcon),
                contentDescription = null,
                tint = resolvedFg,
                modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            color = resolvedFg,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun HyperTagPill(
    text: String,
    tint: Color = MiuixTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(tint.copy(alpha = 0.14f))
            .padding(horizontal = 9.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun HyperSectionLabel(
    text: String,
    trailing: String? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(end = 24.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SmallTitle(
            text = text,
            insideMargin = PaddingValues(start = 24.dp, top = 10.dp, end = 12.dp, bottom = 6.dp),
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                fontSize = 12.5.sp,
                color = colors.onBackgroundVariant,
            )
        }
    }
}
