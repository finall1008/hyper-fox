package org.midorinext.android.ui.browser

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.material.TeakGlassIconButton
import com.aritxonly.teak.common.material.TeakGlassSurface
import com.aritxonly.teak.common.material.teakGlassControlShadow
import com.kyant.shapes.Capsule
import mozilla.components.browser.icons.BrowserIcons
import mozilla.components.browser.icons.compose.Loader
import mozilla.components.browser.icons.compose.Placeholder
import mozilla.components.browser.icons.compose.WithIcon
import mozilla.components.browser.state.state.TabSessionState
import org.midorinext.android.R
import org.midorinext.android.newtab.isNativeHomeUrl
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun BrowserTabStrip(
    tabs: List<TabSessionState>,
    selectedTabId: String?,
    browserIcons: BrowserIcons,
    onTabSelected: (String) -> Unit,
    onTabClosed: (String) -> Unit,
    onNewTab: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    val tabIds = tabs.map { it.id }
    LaunchedEffect(selectedTabId, tabIds, compact) {
        val selectedIndex = tabs.indexOfFirst { it.id == selectedTabId }
        if (selectedIndex >= 0) listState.animateScrollToItem(selectedIndex)
    }

    val colors = MiuixTheme.colorScheme
    val stripHeight = if (compact) 40.dp else 44.dp
    val tabWidth = if (compact) 140.dp else 176.dp
    val capsuleShape = Capsule()

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(stripHeight)
                .teakGlassControlShadow(capsuleShape),
        ) {
            TeakGlassSurface(
                modifier = Modifier.fillMaxSize(),
                shape = capsuleShape,
            ) {
                LazyRow(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items(tabs, key = { it.id }) { tab ->
                        val isSelected = tab.id == selectedTabId
                        Box(
                            modifier = Modifier
                                .width(tabWidth)
                                .height(stripHeight - 6.dp)
                                .clip(capsuleShape)
                                .background(
                                    if (isSelected) colors.surfaceContainer.copy(alpha = 0.92f)
                                    else Color.Transparent,
                                )
                                .clickable(role = Role.Tab) { onTabSelected(tab.id) }
                                .semantics { selected = isSelected },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(start = 10.dp, end = 4.dp),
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
                                    text = if (isNativeHomeUrl(tab.content.url)) {
                                        stringResource(R.string.browser_new_tab)
                                    } else {
                                        tab.content.title.ifBlank {
                                            stringResource(
                                                if (tab.content.private) R.string.browser_new_tab_private
                                                else R.string.browser_new_tab,
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 13.sp,
                                    fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                                    color = if (isSelected) colors.onSurface else colors.onSurfaceVariantSummary,
                                )

                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .clickable(
                                            role = Role.Button,
                                            onClickLabel = stringResource(R.string.tab_tray_close_tab),
                                        ) {
                                            onTabClosed(tab.id)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.icons_close),
                                        contentDescription = null,
                                        tint = colors.onSurfaceVariantSummary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        TeakGlassIconButton(
            onClick = onNewTab,
            size = stripHeight,
        ) {
            Icon(
                painter = painterResource(R.drawable.icons_add_tab),
                contentDescription = stringResource(R.string.browser_new_tab),
                tint = colors.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
