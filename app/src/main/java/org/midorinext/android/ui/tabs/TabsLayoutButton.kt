package org.midorinext.android.ui.tabs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import org.midorinext.android.R
import org.midorinext.android.preferences.app.TabsViewOption
import org.midorinext.android.preferences.app.nextTabsViewOption
import org.midorinext.android.ui.preferences.tabsViewOptions
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun TabsLayoutButton(
    tabsViewOption: TabsViewOption,
    onCycleTabsView: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val nextView = tabsViewOption.nextTabsViewOption()
    val currentLabel = stringResource(tabsViewOptions[tabsViewOption] ?: R.string.available_tabs_view_grid)
    val nextLabel = stringResource(tabsViewOptions.getValue(nextView))
    val actionLabel = stringResource(R.string.tab_tray_switch_view, nextLabel)
    val nextIcon = when (nextView) {
        TabsViewOption.CAROUSEL -> R.drawable.icons_view_carousel
        TabsViewOption.LIST -> R.drawable.icons_list
        else -> R.drawable.icons_grid
    }
    val colors = MiuixTheme.colorScheme

    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onCycleTabsView)
            .testTag("tabs_layout_toggle")
            .semantics {
                contentDescription = actionLabel
                stateDescription = currentLabel
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(nextIcon),
            contentDescription = null,
            tint = if (enabled) colors.onSurface else colors.disabledOnSurface,
            modifier = Modifier.size(20.dp),
        )
    }
}
