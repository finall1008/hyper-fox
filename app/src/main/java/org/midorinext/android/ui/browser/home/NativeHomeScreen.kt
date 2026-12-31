package org.midorinext.android.ui.browser.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.core.view.WindowCompat
import com.aritxonly.teak.common.settings.hostActivity
import org.midorinext.android.ui.theme.LocalMidoriTheme
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import com.aritxonly.teak.common.material.LocalTeakMaterialSpec
import com.aritxonly.teak.common.material.TeakGlassRecipes
import com.aritxonly.teak.common.material.TeakGlassSurface
import com.aritxonly.teak.common.material.teakGlassControlShadow
import com.aritxonly.teak.common.modal.AlertDialog as TeakAlertDialog
import com.aritxonly.teak.common.modal.TeakAnchoredGlassMenu
import com.aritxonly.teak.common.modal.TextButton as TeakTextButton
import com.aritxonly.teak.common.theme.TeakUiStyle
import com.kyant.shapes.Capsule
import org.midorinext.android.R
import org.midorinext.android.ext.toCleanHost
import org.midorinext.android.newtab.HomeWallpaper
import org.midorinext.android.newtab.HomeWallpaperSelection
import org.midorinext.android.newtab.defaultHomeShortcuts
import org.midorinext.android.newtab.homeIconOrigin
import org.midorinext.android.newtab.publicHomeUrl
import org.midorinext.android.preferences.app.HomeShortcut
import org.midorinext.android.ui.nav.NavDestination
import org.midorinext.android.ui.tabs.TabThumbnail
import org.midorinext.android.ui.theme.HyperOnBackgroundDark
import org.midorinext.android.ui.theme.HyperOnBackgroundLight
import org.midorinext.android.ui.theme.HyperSurfaceVariantDark
import org.midorinext.android.ui.theme.HyperSurfaceVariantLight
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val HomeCardShape = TeakContinuousCornerShape(HomeCardCornerRadius)

@Composable
fun NativeHomeScreen(
    tabId: String?,
    onOpenUrl: (String) -> Unit,
    onSelectTab: (String) -> Unit,
    onSwitchBrowsingMode: () -> Unit,
    onSearch: () -> Unit,
    onFirstFrameDrawn: (String?) -> Unit,
    navigateTo: (NavDestination) -> Unit,
    modifier: Modifier = Modifier,
    extraBottomPadding: Dp = 0.dp,
    viewModel: NativeHomeViewModel = hiltViewModel(),
) {
    val storedPreferences by viewModel.preferences.collectAsStateWithLifecycle()
    val preferences = storedPreferences ?: return
    LaunchedEffect(tabId) {
        viewModel.initialize()
    }
    val recent = if (!preferences.hideHomeRecentVisits) {
        viewModel.recentVisits.collectAsStateWithLifecycle().value
    } else emptyList()
    val continuation = if (!preferences.hideHomeContinue) {
        viewModel.continuation.collectAsStateWithLifecycle().value
    } else null
    val blocked = if (!preferences.hideHomePrivacy) {
        viewModel.blockedCount.collectAsStateWithLifecycle().value
    } else 0L

    val configuration = LocalConfiguration.current
    val windowSize = LocalWindowInfo.current.containerSize
    val shortcuts = if (preferences.homeShortcutsInitialized) {
        preferences.homeShortcutsList
    } else {
        remember { defaultHomeShortcuts() }
    }
    val shortcutState = rememberHomeShortcutUiState()
    var homeMenuAnchor by remember { mutableStateOf<Rect?>(null) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    val haptics = LocalHapticFeedback.current
    val homeOptionsLabel = stringResource(R.string.home_context_menu)
    val wallpaperId = preferences.homeWallpaperId
    val wallpaperSelection = HomeWallpaperSelection.fromId(wallpaperId)
    val wallpaperAsset by key(wallpaperId) {
        produceState(viewModel.cachedWallpaper(wallpaperId), viewModel, wallpaperId) {
            if (value == null) value = viewModel.loadWallpaper(wallpaperId)
        }
    }
    LaunchedEffect(tabId, wallpaperAsset) {
        if (wallpaperAsset == null) return@LaunchedEffect
        withFrameNanos { }
        withFrameNanos { }
        onFirstFrameDrawn(tabId)
    }

    val colors = MiuixTheme.colorScheme
    val fallbackSolidColor = (wallpaperSelection as? HomeWallpaperSelection.BuiltIn)?.wallpaper?.color?.let { Color(it) }
    val loadingBackground = fallbackSolidColor ?: colors.background
    val resolvedAsset = wallpaperAsset
    if (resolvedAsset == null) {
        Box(
            modifier
                .fillMaxSize()
                .background(loadingBackground)
                .testTag("native_home_loading_background:${wallpaperSelection.id}"),
        )
        return
    }
    val solidColor = if (resolvedAsset.isCustom) null else resolvedAsset.wallpaper.color?.let { Color(it) }
    val background = solidColor ?: colors.background
    val wallpaperBitmap = resolvedAsset.bitmap
    val activeWallpaperId = resolvedAsset.id
    val hasWallpaper = wallpaperBitmap != null || solidColor != null
    val theme = LocalMidoriTheme.current
    val defaultLightStatusBars = !(theme.dark || theme.private)
    val isDarkAppearance = resolveHomeDarkAppearance(
        solidColor = solidColor,
        themeDark = theme.dark || theme.private,
    )
    val homeLightStatusBars = !isDarkAppearance
    val hostView = LocalView.current
    DisposableEffect(hostView, homeLightStatusBars, defaultLightStatusBars) {
        if (!hostView.isInEditMode) {
            hostView.context.hostActivity()?.window?.let { window ->
                WindowCompat.getInsetsController(window, window.decorView)
                    .isAppearanceLightStatusBars = homeLightStatusBars
            }
        }
        onDispose {
            if (!hostView.isInEditMode) {
                hostView.context.hostActivity()?.window?.let { window ->
                    WindowCompat.getInsetsController(window, window.decorView)
                        .isAppearanceLightStatusBars = defaultLightStatusBars
                }
            }
        }
    }
    val materialSpec = LocalTeakMaterialSpec.current
    val useGlassCards = hasWallpaper && !TeakUiStyle.isClassic
    val wallpaperBackdrop = rememberLayerBackdrop { drawContent() }
    val recordWallpaperBackdrop = useGlassCards && materialSpec.textureBlurEnabled
    val activeGlassBackdrop = if (recordWallpaperBackdrop) wallpaperBackdrop else null
    val foreground = if (isDarkAppearance) HyperOnBackgroundDark else HyperOnBackgroundLight
    val dividerColor = if (isDarkAppearance) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.10f)
    val palette = HomePalette(
        primary = if (hasWallpaper) foreground else colors.onSurface,
        secondary = if (hasWallpaper) {
            foreground.copy(alpha = if (isDarkAppearance) 0.74f else 0.68f)
        } else {
            colors.onSurfaceVariantSummary
        },
        panel = if (hasWallpaper) {
            (if (isDarkAppearance) Color(0xFF1C1C1E) else Color.White).copy(alpha = 0.76f)
        } else {
            colors.surfaceContainer
        },
        panelBorder = if (hasWallpaper && !useGlassCards) BorderStroke(0.6.dp, dividerColor) else null,
        divider = if (hasWallpaper) dividerColor else colors.dividerLine,
        tile = if (hasWallpaper) Color.White.copy(alpha = 0.90f) else lerp(colors.surfaceVariant, colors.surfaceContainer, 0.35f),
        thumbnailPlaceholder = if (hasWallpaper) {
            if (isDarkAppearance) HyperSurfaceVariantDark else HyperSurfaceVariantLight
        } else {
            colors.surfaceVariant
        },
        shadow = if (wallpaperBitmap != null) {
            if (isDarkAppearance) {
                Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 1f), 4f)
            } else {
                Shadow(Color.White.copy(alpha = 0.70f), Offset(0f, 1f), 6f)
            }
        } else {
            null
        },
        isDark = isDarkAppearance,
        useGlass = useGlassCards,
    )
    val shortcutWidth = (if (preferences.homeLargeShortcuts) 86 else 70) * configuration.fontScale.coerceAtLeast(1f)
    val shortcutColumns = ((windowSize.width / LocalDensity.current.density - 60) / shortcutWidth)
        .toInt().coerceIn(if (configuration.fontScale > 1.2f) 2 else 3, 6)
    val listState = rememberLazyListState()
    val thumbnailContent = remember(preferences, recent, continuation, blocked, background, configuration, windowSize, wallpaperAsset) {
        listOf(preferences, recent, continuation, blocked, background, configuration, windowSize, wallpaperAsset)
    }
    val thumbnailModifier = rememberNativeHomeThumbnail(
        tabId = tabId,
        contentKey = thumbnailContent,
        scrolling = listState.isScrollInProgress,
        onThumbnail = viewModel::updateThumbnail,
    )

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier
            .fillMaxSize()
            .then(thumbnailModifier)
            .background(background)
            .onGloballyPositioned { rootOrigin = it.positionInWindow() }
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { position ->
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    homeMenuAnchor = Rect(rootOrigin + position, Size(2f, 2f))
                })
            }
            .semantics {
                onLongClick(label = homeOptionsLabel) {
                    homeMenuAnchor = Rect(rootOrigin + Offset(48f, 120f), Size(2f, 2f))
                    true
                }
            }
            .testTag("native_home_background:$activeWallpaperId"),
    ) {
        // Static background layer recorded into wallpaperBackdrop when glass cards are active;
        // kept strictly outside LazyColumn so foreground cards sample it without RenderNode cycles.
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(
                    if (recordWallpaperBackdrop) Modifier.layerBackdrop(wallpaperBackdrop)
                    else Modifier,
                )
                .background(background),
        ) {
            if (wallpaperBitmap != null) {
                Image(
                    wallpaperBitmap.asImageBitmap(),
                    null,
                    Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                )
            } else if (solidColor == null) {
                Box(Modifier.matchParentSize().homeGrain())
            }
        }

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .testTag("native_home"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusBarTop + 14.dp,
                bottom = navBarBottom + 96.dp + extraBottomPadding,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "header") {
                CompositionLocalProvider(LocalContentColor provides palette.primary) {
                    NativeHomeHeader(
                        private = false,
                        onSwitchBrowsingMode = onSwitchBrowsingMode,
                        showLogo = !preferences.hideHomeLogo,
                        onCustomize = if (preferences.hideHomeCustomizeShortcut) null else {
                            { navigateTo(NavDestination.HomepageSettings) }
                        },
                        wallpaper = hasWallpaper,
                        wallpaperTint = foreground,
                        wallpaperDark = isDarkAppearance,
                        wallpaperShadow = palette.shadow,
                        glassBackdrop = activeGlassBackdrop,
                        onSearch = onSearch,
                    )
                }
            }

            if (!preferences.hideHomeShortcuts) {
                item(key = "shortcuts") {
                    HomeCardContainer(palette = palette, backdrop = activeGlassBackdrop) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            HomeSectionHeading(R.string.home_shortcuts, palette, R.string.home_show_all) {
                                shortcutState.collectionId = ""
                            }
                            HomeShortcutGrid(
                                sites = shortcuts.filter { it.parentId.isEmpty() },
                                allSites = shortcuts,
                                preferences = preferences,
                                columns = shortcutColumns,
                                palette = palette,
                                wallpaper = hasWallpaper,
                                viewModel = viewModel,
                                dataReady = true,
                                state = shortcutState,
                                onOpenUrl = onOpenUrl,
                            )
                        }
                    }
                }
            }

            if (!preferences.hideHomePrivacy) {
                item(key = "privacy") {
                    HomeCard(
                        palette = palette,
                        backdrop = activeGlassBackdrop,
                        modifier = Modifier.testTag("native_home_protection"),
                        onClick = { navigateTo(NavDestination.AdBlockSettings) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(TeakContinuousCornerShape(11.dp))
                                    .background(
                                        if (hasWallpaper) {
                                            foreground.copy(alpha = if (isDarkAppearance) 0.14f else 0.08f)
                                        } else {
                                            colors.primary.copy(alpha = 0.12f)
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painterResource(mozilla.components.ui.icons.R.drawable.mozac_ic_shield_24),
                                    null,
                                    tint = if (hasWallpaper) palette.primary else colors.primary,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Text(
                                text = stringResource(R.string.home_blocked, blocked),
                                modifier = Modifier.weight(1f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.primary,
                            )
                            Icon(
                                painterResource(R.drawable.icons_chevron_forward),
                                null,
                                Modifier.size(16.dp),
                                tint = palette.secondary,
                            )
                        }
                    }
                }
            }

            if (!preferences.hideHomeContinue && continuation != null) {
                item(key = "continue") {
                    HomeCardContainer(palette = palette, backdrop = activeGlassBackdrop) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp, bottom = 6.dp),
                        ) {
                            HomeSectionHeading(
                                title = R.string.home_continue,
                                palette = palette,
                                modifier = Modifier.padding(horizontal = 14.dp),
                            )
                            val continueInteractions = remember { MutableInteractionSource() }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .homePressFeedback(continueInteractions)
                                    .clickable(
                                        interactionSource = continueInteractions,
                                        indication = ripple(),
                                        role = Role.Button,
                                    ) { onSelectTab(continuation.tabId) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                                    .testTag("native_home_continue"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    Modifier
                                        .size(56.dp)
                                        .clip(TeakContinuousCornerShape(14.dp))
                                        .background(palette.thumbnailPlaceholder),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    HomeFavicon(continuation.url, viewModel, true, Modifier.size(26.dp))
                                    TabThumbnail(continuation.tabId, false, viewModel.thumbnailStorage)
                                }
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(
                                        text = continuation.title.ifBlank { continuation.url.toCleanHost() },
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.primary,
                                    )
                                    Text(
                                        text = continuation.url.toCleanHost(),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 12.5.sp,
                                        color = palette.secondary,
                                    )
                                }
                                Icon(
                                    painterResource(R.drawable.icons_chevron_forward),
                                    null,
                                    Modifier.size(16.dp),
                                    tint = palette.secondary,
                                )
                            }
                        }
                    }
                }
            }

            if (!preferences.hideHomeRecentVisits && recent.isNotEmpty()) {
                item(key = "recent") {
                    HomeCardContainer(palette = palette, backdrop = activeGlassBackdrop) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp, bottom = 6.dp),
                        ) {
                            HomeSectionHeading(
                                title = R.string.home_recent_visits,
                                palette = palette,
                                action = R.string.home_show_all,
                                modifier = Modifier.padding(horizontal = 14.dp),
                                onAction = { navigateTo(NavDestination.History) },
                            )
                            val visibleRecent = recent.take(4)
                            visibleRecent.forEachIndexed { index, page ->
                                key(page.url) {
                                    if (index > 0) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            thickness = 0.5.dp,
                                            color = palette.divider,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 58.dp)
                                            .clickable(role = Role.Button) { onOpenUrl(page.url) }
                                            .padding(horizontal = 16.dp, vertical = 10.dp)
                                            .testTag("native_home_recent"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    ) {
                                        Box(
                                            Modifier
                                                .size(36.dp)
                                                .clip(TeakContinuousCornerShape(11.dp))
                                                .background(palette.tile),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            HomeFavicon(page.url, viewModel, true, Modifier.size(20.dp))
                                        }
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = page.title,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontSize = 14.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = palette.primary,
                                            )
                                            Text(
                                                text = page.url.toCleanHost(),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                fontSize = 12.5.sp,
                                                color = palette.secondary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (!preferences.hideHomeCustomizeShortcut) {
                item(key = "customize") {
                    if (palette.useGlass) {
                        val capsuleShape = Capsule()
                        val customizeInteractions = remember { MutableInteractionSource() }
                        val customizeRecipe = remember(materialSpec.fineTuning) {
                            TeakGlassRecipes.floatingNavigation(materialSpec.fineTuning)
                        }
                        val customizeTint = remember(
                            palette.isDark,
                            activeGlassBackdrop != null,
                            materialSpec.fineTuning,
                        ) {
                            homeControlGlassTint(
                                isDark = palette.isDark,
                                blurEnabled = activeGlassBackdrop != null,
                                fineTuning = materialSpec.fineTuning,
                            )
                        }
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .homePressFeedback(customizeInteractions)
                                    .teakGlassControlShadow(
                                        shape = capsuleShape,
                                        isDarkOverride = palette.isDark,
                                    ),
                            ) {
                                TeakGlassSurface(
                                    shape = capsuleShape,
                                    recipe = customizeRecipe,
                                    tint = customizeTint,
                                    baseAlpha = 0f,
                                    backdrop = activeGlassBackdrop,
                                    flatBackgroundColor = colors.surfaceContainer,
                                    isDarkOverride = palette.isDark,
                                ) {
                                    HomeSoftGlowSheen(isDark = palette.isDark)
                                    Row(
                                        modifier = Modifier
                                            .clickable(
                                                interactionSource = customizeInteractions,
                                                indication = ripple(),
                                                role = Role.Button,
                                                onClick = { navigateTo(NavDestination.HomepageSettings) },
                                            )
                                            .padding(horizontal = 18.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(
                                            painterResource(R.drawable.icons_settings),
                                            null,
                                            Modifier.size(16.dp),
                                            tint = palette.primary,
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.menu_customize_homepage),
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = palette.primary,
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        TextButton(
                            onClick = { navigateTo(NavDestination.HomepageSettings) },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.textButtonColors(contentColor = palette.secondary),
                        ) {
                            Icon(painterResource(R.drawable.icons_settings), null, Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.menu_customize_homepage),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }
        }

        TeakAnchoredGlassMenu(
            visible = homeMenuAnchor != null,
            onDismiss = { homeMenuAnchor = null },
            anchorInWindow = homeMenuAnchor ?: Rect.Zero,
            minWidth = 210.dp,
            modifier = Modifier.testTag("home_context_menu"),
        ) {
            HomeGlassMenuItem(
                icon = R.drawable.icons_settings,
                label = stringResource(R.string.menu_customize_homepage),
                modifier = Modifier.testTag("home_context_customize"),
                onClick = {
                    homeMenuAnchor = null
                    navigateTo(NavDestination.HomepageSettings)
                },
            )
            HomeGlassMenuItem(
                icon = R.drawable.icons_add_tab,
                label = stringResource(R.string.home_add_shortcut),
                modifier = Modifier.testTag("home_context_add_shortcut"),
                onClick = {
                    homeMenuAnchor = null
                    shortcutState.pickerParentId = ""
                },
            )
            HomeGlassMenuItem(
                icon = R.drawable.icons_folder_add,
                label = stringResource(R.string.home_add_folder),
                modifier = Modifier.testTag("home_context_add_folder"),
                onClick = {
                    homeMenuAnchor = null
                    shortcutState.folderEditorId = null
                    shortcutState.showFolderEditor = true
                },
            )
        }
    }

    if (preferences.homeShortcutsInitialized) {
        HomeShortcutDialogs(shortcutState, shortcuts, viewModel, true, onOpenUrl)
    }
}

@Composable
private fun HomeGlassMenuItem(
    icon: Int,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = colors.onSurface,
            modifier = Modifier.size(19.dp),
        )
        Text(
            text = label,
            color = colors.onSurface,
            fontSize = 15.sp,
            modifier = Modifier.weight(1f),
        )
    }
}

@Immutable
internal class HomePalette(
    val primary: Color,
    val secondary: Color,
    val panel: Color,
    val panelBorder: BorderStroke?,
    val divider: Color,
    val tile: Color,
    val thumbnailPlaceholder: Color,
    val shadow: Shadow?,
    val isDark: Boolean,
    val useGlass: Boolean,
)

@Composable
private fun HomeSectionHeading(
    title: Int,
    palette: HomePalette,
    action: Int? = null,
    modifier: Modifier = Modifier,
    onAction: () -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 36.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(title),
            modifier = Modifier.weight(1f),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = palette.primary,
        )
        if (action != null) {
            TextButton(
                onClick = onAction,
                contentPadding = PaddingValues(horizontal = 8.dp),
                modifier = Modifier.heightIn(min = 36.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = palette.secondary),
            ) {
                Text(stringResource(action), fontSize = 12.5.sp)
                Spacer(Modifier.width(2.dp))
                Icon(painterResource(R.drawable.icons_chevron_forward), null, Modifier.size(13.dp))
            }
        }
    }
}

@Composable
private fun HomeCardContainer(
    palette: HomePalette,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    if (palette.useGlass) {
        val materialSpec = LocalTeakMaterialSpec.current
        val activeBackdrop = if (materialSpec.textureBlurEnabled) backdrop else null
        val recipe = remember(materialSpec.fineTuning) {
            homeCardGlassRecipe(materialSpec.fineTuning)
        }
        val tint = remember(palette.isDark, activeBackdrop != null, materialSpec.fineTuning) {
            homeCardGlassTint(
                isDark = palette.isDark,
                blurEnabled = activeBackdrop != null,
                fineTuning = materialSpec.fineTuning,
            )
        }
        Box(
            modifier = modifier
                .fillMaxWidth()
                .teakGlassControlShadow(
                    shape = HomeCardShape,
                    isDarkOverride = palette.isDark,
                ),
        ) {
            TeakGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = HomeCardShape,
                recipe = recipe,
                tint = tint,
                baseAlpha = 0f,
                backdrop = activeBackdrop,
                contentAlignment = Alignment.TopStart,
                flatBackgroundColor = colors.surfaceContainer,
                isDarkOverride = palette.isDark,
            ) {
                HomeSoftGlowSheen(isDark = palette.isDark)
                CompositionLocalProvider(LocalContentColor provides palette.primary) {
                    content()
                }
            }
        }
    } else {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .clip(HomeCardShape)
                .background(palette.panel)
                .then(if (palette.panelBorder != null) Modifier.border(palette.panelBorder, HomeCardShape) else Modifier),
        ) {
            CompositionLocalProvider(LocalContentColor provides palette.primary) {
                content()
            }
        }
    }
}

@Composable
private fun HomeCard(
    palette: HomePalette,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    if (palette.useGlass) {
        HomeCardContainer(
            palette = palette,
            backdrop = backdrop,
            modifier = modifier.homePressFeedback(interactions),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = interactions,
                        indication = ripple(),
                        role = Role.Button,
                        onClick = onClick,
                    ),
            ) {
                content()
            }
        }
    } else {
        Surface(
            onClick = onClick,
            modifier = modifier
                .fillMaxWidth()
                .homePressFeedback(interactions),
            shape = HomeCardShape,
            interactionSource = interactions,
            color = palette.panel,
            contentColor = palette.primary,
            border = palette.panelBorder,
            content = content,
        )
    }
}

@Composable
internal fun HomeFavicon(url: String?, viewModel: NativeHomeViewModel, enabled: Boolean, modifier: Modifier = Modifier) {
    val cached = remember(viewModel, url) { url?.let(viewModel::cachedFavicon) }
    val icon = if (enabled && url != null) {
        remember(viewModel, url) { viewModel.favicon(url) }.collectAsStateWithLifecycle(initialValue = cached).value
    } else cached
    val colors = MiuixTheme.colorScheme
    if (icon != null) {
        Image(icon.bitmap.asImageBitmap(), null, modifier.testTag("home_favicon:${homeIconOrigin(url!!)}"))
    } else if (url == null) {
        Icon(painterResource(R.drawable.icons_internet), null, modifier, tint = colors.onSurfaceVariantSummary)
    } else {
        Box(
            modifier
                .clip(RoundedCornerShape(6.dp))
                .background(colors.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = url.toCleanHost().firstOrNull()?.uppercase().orEmpty(),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
internal fun HomeShortcutEditor(
    site: HomeShortcut?,
    busy: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var title by rememberSaveable(site?.id) { mutableStateOf(site?.title.orEmpty()) }
    var url by rememberSaveable(site?.id) { mutableStateOf(site?.url.orEmpty()) }
    var attempted by rememberSaveable(site?.id) { mutableStateOf(false) }
    val valid = title.isNotBlank() && publicHomeUrl(url) != null

    TeakAlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        miuixTitle = stringResource(if (site == null) R.string.home_add_shortcut else R.string.home_edit_shortcut),
        renderTextContentInMiuix = true,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                MiuixTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = stringResource(R.string.home_shortcut_title),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_shortcut_title"),
                )
                MiuixTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = stringResource(R.string.home_shortcut_url),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_shortcut_url"),
                )
                if (attempted && !valid) {
                    Text(
                        text = stringResource(R.string.home_shortcut_invalid),
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.5.sp,
                    )
                }
            }
        },
        confirmButton = {
            TeakTextButton(
                enabled = !busy,
                onClick = {
                    attempted = true
                    if (valid) onSave(title, url)
                },
                miuixText = stringResource(R.string.browser_save_tab_group),
                primary = true,
                modifier = Modifier.testTag("home_shortcut_save"),
                content = {},
            )
        },
        dismissButton = {
            TeakTextButton(
                onClick = onDismiss,
                miuixText = stringResource(R.string.adblock_cancel),
                content = {},
            )
        },
    )
}
