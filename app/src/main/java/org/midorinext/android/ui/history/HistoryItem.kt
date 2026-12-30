package org.midorinext.android.ui.history

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import mozilla.components.browser.icons.BrowserIcons
import mozilla.components.concept.storage.VisitInfo
import org.midorinext.android.ui.widgets.HyperCard
import org.midorinext.android.ui.widgets.HyperMenuAction
import org.midorinext.android.ui.widgets.HyperSiteCardRow

data class MenuItem(
    val title: String,
    @DrawableRes val icon: Int,
    val danger: Boolean = false,
    val onClick: () -> Unit,
)

@Composable
fun HistoryItem(
    visit: VisitInfo,
    browserIcons: BrowserIcons,
    onItemSelected: (visit: VisitInfo, private: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    menuItems: List<MenuItem> = listOf(),
) {
    HyperCard(
        modifier = modifier,
        insideMargin = PaddingValues(0.dp),
    ) {
        HyperSiteCardRow(
            title = visit.title,
            url = visit.url,
            browserIcons = browserIcons,
            onClick = { onItemSelected(visit, false) },
            menuItems = if (menuItems.isNotEmpty()) {
                {
                    menuItems.map { item ->
                        HyperMenuAction(
                            label = item.title,
                            icon = item.icon,
                            danger = item.danger,
                            onClick = item.onClick,
                        )
                    }
                }
            } else {
                null
            },
        )
    }
}
