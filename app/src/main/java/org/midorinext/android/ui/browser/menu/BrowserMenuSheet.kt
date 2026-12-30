package org.midorinext.android.ui.browser.menu

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import com.aritxonly.teak.common.modal.MiuixBottomSheet
import com.aritxonly.teak.common.modal.SheetHeight
import org.midorinext.android.R
import org.midorinext.android.ui.nav.NavDestination
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val MenuCardShape = TeakContinuousCornerShape(24.dp)

@Composable
internal fun sheetGlassCardColor(): Color {
    val colors = MiuixTheme.colorScheme
    val isDark = colors.background.luminance() < 0.5f
    return if (isDark) {
        colors.surfaceContainer.copy(alpha = 0.60f)
    } else {
        Color.White.copy(alpha = 0.72f)
    }
}

@Composable
internal fun BrowserMenuSheet(
    onDismissRequest: () -> Unit,
    show: Boolean = true,
    navigation: @Composable ((dismiss: () -> Unit) -> Unit)? = null,
    content: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit,
) {
    val dismiss = { onDismissRequest() }

    MiuixBottomSheet(
        show = show,
        onDismissRequest = onDismissRequest,
        sheetHeight = SheetHeight.MEDIUM,
        contentFadeHeight = 8.dp,
        headerContent = {
            navigation?.invoke(dismiss)
        },
        modifier = Modifier.testTag("browser_menu_sheet"),
    ) { padding ->
        val layoutDirection = LocalLayoutDirection.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 14.dp + padding.calculateStartPadding(layoutDirection),
                    end = 14.dp + padding.calculateEndPadding(layoutDirection),
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding() + 14.dp,
                )
                .testTag("browser_menu_content"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            content(dismiss)
        }
    }
}

@Composable
internal fun BrowserMenuMainContent(
    showDefaultPrompt: Boolean,
    extensionCount: Int,
    onNavigate: (NavDestination) -> Unit,
    onSetDefault: () -> Unit,
    onDismissDefault: () -> Unit,
    showPageActions: Boolean = false,
    pageActions: @Composable () -> Unit = {},
    extensionSection: (@Composable () -> Unit)? = null,
    moreOptions: @Composable () -> Unit = {},
    account: @Composable () -> Unit = {},
) {
    val colors = MiuixTheme.colorScheme
    BrowserMenuGroup { account() }
    BrowserMenuGroup {
        pageActions()
        BrowserMenuRow(
            text = stringResource(R.string.adblock_settings_title),
            icon = R.drawable.icons_lock,
            onClick = { onNavigate(NavDestination.AdBlockSettings) },
            modifier = Modifier.testTag("browser_menu_protection"),
        )
        if (extensionSection != null) {
            extensionSection()
        } else {
            BrowserMenuRow(
                text = stringResource(R.string.extensions_title),
                icon = R.drawable.icons_menu_extensions,
                onClick = { onNavigate(NavDestination.Extensions) },
                trailing = if (extensionCount > 0) {
                    {
                        Text(
                            text = extensionCount.toString(),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                } else null,
                modifier = Modifier.testTag("browser_menu_extensions"),
            )
        }
        moreOptions()
    }
    BrowserMenuGroup { BrowserMenuLibrary(onNavigate) }
    BrowserMenuGroup {
        if (!showPageActions) {
            BrowserMenuRow(
                text = stringResource(R.string.menu_customize_homepage),
                icon = R.drawable.icons_home,
                onClick = { onNavigate(NavDestination.HomepageSettings) },
                modifier = Modifier.testTag("browser_menu_customize_homepage"),
            )
        }
        BrowserMenuRow(
            text = stringResource(R.string.settings),
            icon = R.drawable.icons_settings,
            onClick = { onNavigate(NavDestination.Preferences) },
            modifier = Modifier.testTag("browser_menu_settings"),
        )
    }
    if (showDefaultPrompt) {
        DefaultBrowserBanner(onSetDefault, onDismissDefault)
    }
}

@Composable
internal fun BrowserMenuGroup(content: @Composable ColumnScope.() -> Unit) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MenuCardShape)
            .background(colors.dividerLine.copy(alpha = 0.22f)),
        verticalArrangement = Arrangement.spacedBy(0.5.dp),
    ) {
        content()
    }
}

@Composable
internal fun BrowserMenuRow(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    trailing: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    checked: Boolean? = null,
) {
    val colors = MiuixTheme.colorScheme
    val contentColor = colors.onSurface
    val interaction = if (checked == null) {
        Modifier.clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    } else {
        Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = { onClick() })
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(sheetGlassCardColor())
            .then(interaction)
            .heightIn(min = 48.dp)
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor.copy(alpha = if (enabled) 1f else 0.38f)) {
            if (icon != null) {
                Icon(
                    painterResource(icon),
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                    tint = colors.onSurfaceVariantSummary.copy(alpha = if (enabled) 1f else 0.38f),
                )
            }
            Text(
                text = text,
                modifier = Modifier.weight(1f),
                fontSize = 15.5.sp,
                color = contentColor.copy(alpha = if (enabled) 1f else 0.38f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            trailing?.invoke()
        }
    }
}

@Composable
private fun BrowserMenuLibrary(onNavigate: (NavDestination) -> Unit) {
    BrowserMenuActionGrid { range ->
        BrowserMenuLibraryItems(onNavigate, range)
    }
}

@Composable
internal fun BrowserMenuActionGrid(content: @Composable RowScope.(range: IntRange) -> Unit) {
    val largeText = LocalDensity.current.fontScale >= 1.3f || LocalConfiguration.current.screenWidthDp < 360
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        val ranges = if (largeText) listOf(0..1, 2..3) else listOf(0..3)
        ranges.forEach { range ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                content(range)
            }
        }
    }
}

@Composable
private fun RowScope.BrowserMenuLibraryItems(onNavigate: (NavDestination) -> Unit, range: IntRange = 0..3) {
    val labels = listOf(R.string.history, R.string.bookmarks, R.string.browser_downloads, R.string.settings_passwords_title)
    val icons = listOf(R.drawable.icons_menu_history, R.drawable.icons_menu_bookmarks, R.drawable.icons_download, R.drawable.icons_password)
    val tags = listOf("browser_menu_history", "browser_menu_bookmarks", "browser_menu_downloads", "browser_menu_passwords")
    val destinations = listOf(NavDestination.History, NavDestination.Bookmarks, NavDestination.Downloads, NavDestination.SavedPasswords)
    range.forEach { index ->
        BrowserMenuAction(stringResource(labels[index]), icons[index], tags[index]) { onNavigate(destinations[index]) }
    }
}

@Composable
internal fun RowScope.BrowserMenuAction(
    label: String,
    @DrawableRes icon: Int,
    tag: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .background(sheetGlassCardColor())
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .heightIn(min = 66.dp)
            .padding(horizontal = 6.dp, vertical = 10.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(colors.surfaceVariant.copy(alpha = if (enabled) 0.85f else 0.4f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(19.dp),
                tint = colors.onSurface.copy(alpha = if (enabled) 1f else 0.36f),
            )
        }
        Text(
            text = label,
            modifier = Modifier.fillMaxWidth(),
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = colors.onSurface.copy(alpha = if (enabled) 0.92f else 0.36f),
        )
    }
}

@Composable
private fun DefaultBrowserBanner(onClick: () -> Unit, onDismiss: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MenuCardShape)
            .background(sheetGlassCardColor())
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 18.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(TeakContinuousCornerShape(12.dp))
                .background(colors.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.icons_internet),
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = stringResource(R.string.hyperfox_b_menu_default_browser_title),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Text(
                text = stringResource(R.string.hyperfox_b_menu_default_browser_desc),
                fontSize = 12.5.sp,
                color = colors.onSurfaceVariantSummary,
            )
        }
        IconButton(onClick = onDismiss) {
            Icon(
                painterResource(R.drawable.icons_close),
                contentDescription = stringResource(R.string.menu_dismiss_default_prompt),
                tint = colors.onSurfaceVariantSummary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
