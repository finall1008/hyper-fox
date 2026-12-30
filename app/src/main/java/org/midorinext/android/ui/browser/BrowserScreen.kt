package org.midorinext.android.ui.browser

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.core.view.WindowCompat
import com.aritxonly.teak.common.settings.hostActivity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import com.aritxonly.teak.common.material.TeakGlassIconButton
import com.aritxonly.teak.common.material.TeakGlassSurface
import com.aritxonly.teak.common.material.teakGlassControlShadow
import com.aritxonly.teak.common.modal.AlertDialog as TeakAlertDialog
import com.aritxonly.teak.common.modal.MiuixBottomSheet
import com.aritxonly.teak.common.modal.RegisterAdvancedMaterialModalBackdrop
import com.aritxonly.teak.common.modal.SheetHeight
import com.aritxonly.teak.common.modal.TeakAnchoredGlassMenu
import com.aritxonly.teak.common.modal.TextButton as TeakTextButton
import com.kyant.shapes.Capsule
import mozilla.components.concept.engine.EngineView
import mozilla.components.support.ktx.android.content.share
import mozilla.components.ui.icons.R as iconsR
import org.midorinext.android.MidoriApplication
import org.midorinext.android.R
import org.midorinext.android.adblock.AdBlockerAction
import org.midorinext.android.adblock.BlockingLevel
import org.midorinext.android.ext.activity
import org.midorinext.android.ext.getMidoriSERPCategory
import org.midorinext.android.ext.isMidoriUrl
import org.midorinext.android.ext.toCleanHost
import org.midorinext.android.newtab.BrowserSurface
import org.midorinext.android.newtab.browserSurface
import org.midorinext.android.preferences.app.ToolbarPosition
import org.midorinext.android.preferences.app.ToolbarShortcut
import org.midorinext.android.ui.MidoriApplicationViewModel
import org.midorinext.android.ui.browser.home.HomePrivateBrowsing
import org.midorinext.android.ui.browser.home.NativeHomeScreen
import org.midorinext.android.ui.browser.menu.BrowserMenu
import org.midorinext.android.ui.browser.mozaccompose.ComposeFeatureWrapper
import org.midorinext.android.ui.browser.mozaccompose.ContextMenuGestureState
import org.midorinext.android.ui.browser.mozaccompose.EngineView
import org.midorinext.android.ui.browser.mozaccompose.EngineViewFeatures
import org.midorinext.android.ui.browser.mozaccompose.FindInPageFeature
import org.midorinext.android.ui.browser.mozaccompose.GlobalFeatures
import org.midorinext.android.ui.browser.mozaccompose.LocalFindInPageHostedExternally
import org.midorinext.android.ui.browser.mozaccompose.rememberReaderViewFeature
import org.midorinext.android.ui.browser.pullToRefresh.PullToRefreshBox
import org.midorinext.android.ui.browser.toolbar.HideOnScrollToolbar
import org.midorinext.android.ui.browser.toolbar.Toolbar
import org.midorinext.android.ui.browser.toolbar.useCompactTabStrip
import org.midorinext.android.ui.nav.NavDestination
import org.midorinext.android.ui.preferences.BlockingLevelRow
import org.midorinext.android.ui.theme.LocalMidoriTheme
import org.midorinext.android.ui.widgets.TabCounter
import java.util.concurrent.atomic.AtomicLong
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

enum class TabOpening {
    NONE, NORMAL, PRIVATE
}

private val ToolbarActionWidth = 34.dp
private val ToolbarActionRippleRadius = 18.dp

@Composable
fun BrowserScreen(
    navigateTo: (NavDestination) -> Unit,
    appViewModel: MidoriApplicationViewModel = hiltViewModel(),
    viewModel: BrowserScreenViewModel = hiltViewModel(),
    openNewTab: TabOpening = TabOpening.NONE,
    allowSafetyTab: Boolean = true,
) {
    val selectedTabSnapshot by viewModel.selectedTabSnapshot.collectAsStateWithLifecycle()
    val currentUrl = selectedTabSnapshot?.url
    val isFullScreen by viewModel.isFullScreen.collectAsStateWithLifecycle()
    val restoreComplete by viewModel.restoreComplete.collectAsStateWithLifecycle()
    val appPrefs by viewModel.appPreferences.collectAsStateWithLifecycle()
    val toolbarPosition by viewModel.toolbarState.toolbarPosition.collectAsStateWithLifecycle()
    val isTablet = isTabletBrowserLayout()
    val tabStripEnabled = shouldShowTabStrip(appPrefs, isTablet)
    val compactTabStrip = appPrefs.useCompactTabStrip(isTablet)
    val tabStripTabs = if (tabStripEnabled) {
        viewModel.tabStripTabs.collectAsStateWithLifecycle().value
    } else emptyList()
    val private = selectedTabSnapshot?.private == true
    val legacyHomeOrigins by viewModel.legacyHomeOrigins.collectAsStateWithLifecycle()
    val surface = currentUrl?.let { browserSurface(it, selectedTabSnapshot?.private == true, viewModel.isNewTabUrl(it)) }
    val nativeHome = surface == BrowserSurface.HOME
    val privateHome = surface == BrowserSurface.PRIVATE_HOME
    val blankPage = surface == BrowserSurface.BLANK
    val nativeBlockerState by viewModel.nativeBlockerState.collectAsStateWithLifecycle()
    val readerModeStatus by viewModel.readerModeStatus.collectAsStateWithLifecycle()
    val hasParentTab by viewModel.hasParentTab.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val switchBrowsingMode: (Boolean) -> Unit = { privateMode ->
        focusManager.clearFocus()
        keyboard?.hide()
        viewModel.switchBrowsingMode(privateMode)
    }
    val restoredReaderPage = currentUrl?.let { url ->
        url.startsWith("moz-extension://", ignoreCase = true) &&
            url.substringBefore('?').substringBefore('#').endsWith("/readerview.html", ignoreCase = true)
    } == true
    val readerViewFeature = if (readerModeStatus.isAvailable || readerModeStatus.isActive || restoredReaderPage) {
        rememberReaderViewFeature(
            store = viewModel.store,
            engine = viewModel.engine,
            appearance = appPrefs.appearance,
        )
    } else null
    readerViewFeature?.let { ComposeFeatureWrapper(it) }

    var engineViewHolder: EngineView? by remember { mutableStateOf(null) }
    val contextMenuGestureState = remember(selectedTabSnapshot?.id) { ContextMenuGestureState() }
    var pageSummary by remember { mutableStateOf<String?>(null) }
    var retainedSummary by remember { mutableStateOf("") }
    if (pageSummary != null) retainedSummary = pageSummary.orEmpty()
    var showBlockerDialog by remember { mutableStateOf(false) }
    var newTabIntentConsumed by rememberSaveable(openNewTab) { mutableStateOf(false) }
    var nativeHomeReady by remember(selectedTabSnapshot?.id) { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            viewModel.toolbarState.updateFocus(false)
            context.activity?.forceHideKeyboard()
            viewModel.keepPlayingMediaWhileSurfaceIsHidden()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.onBrowserSurfaceVisible()
    }

    LaunchedEffect(openNewTab) {
        if (!newTabIntentConsumed) {
            newTabIntentConsumed = true
            when (openNewTab) {
                TabOpening.NORMAL -> viewModel.openNewMidoriTab(private = false)
                TabOpening.PRIVATE -> viewModel.openNewMidoriTab(private = true)
                else -> {}
            }
        }
    }
    LaunchedEffect(restoreComplete, selectedTabSnapshot?.id, allowSafetyTab) {
        if (allowSafetyTab && restoreComplete && selectedTabSnapshot == null) {
            viewModel.openSafetyTabIfNeeded()
        }
    }

    LaunchedEffect(selectedTabSnapshot, legacyHomeOrigins) {
        val selectedTab = selectedTabSnapshot ?: return@LaunchedEffect
        viewModel.replaceTabWithNewTab(selectedTab.id, selectedTab.url)
    }

    LaunchedEffect(nativeHome, privateHome, blankPage) {
        if (nativeHome || privateHome || blankPage) {
            engineViewHolder = null
            viewModel.toolbarState.updateVisibility(true)
        }
    }

    LaunchedEffect(privateHome, blankPage, selectedTabSnapshot?.id) {
        if (privateHome || blankPage) {
            withFrameNanos { }
            withFrameNanos { }
            (context.applicationContext as MidoriApplication).onNativeHomeFrameDrawn()
            if (privateHome) viewModel.prepareNativeHomeSession(selectedTabSnapshot?.id)
        }
    }

    ShakeToSummarizeEffect(enabled = appPrefs.shakeToSummarizeEnabled) {
        viewModel.summarizeCurrentPage(
            onResult = { summary ->
                if (summary.isBlank()) {
                    appViewModel.showSnackbar(context.getString(R.string.summary_unavailable))
                } else {
                    pageSummary = summary
                }
            },
            onError = { appViewModel.showSnackbar(context.getString(R.string.summary_unavailable)) },
        )
    }

    BackHandler(enabled = appPrefs.closeTabsOnExit && !isFullScreen) {
        appViewModel.quit { context.activity?.quit() }
    }

    BackHandler(enabled = hasParentTab && !isFullScreen) {
        viewModel.returnToParentTab()
    }

    val colors = MiuixTheme.colorScheme
    val bg = colors.background
    val theme = LocalMidoriTheme.current
    val defaultLightStatusBars = !(theme.dark || theme.private)
    val pageThemeColor by viewModel.pageThemeColor.collectAsStateWithLifecycle()
    val pageLoading by viewModel.pageLoading.collectAsStateWithLifecycle()
    val toolbarLoadingProgress by viewModel.toolbarState.loadingProgress.collectAsStateWithLifecycle()
    val isWebPage = !nativeHome && !privateHome && !blankPage
    val lastWebScrollMs = remember { AtomicLong(0L) }
    val onWebScrollActivity = remember(lastWebScrollMs) {
        { lastWebScrollMs.set(SystemClock.uptimeMillis()) }
    }
    val sampledPageTopColor = rememberSampledPageTopColor(
        engineView = engineViewHolder,
        url = currentUrl,
        loadingProgress = toolbarLoadingProgress,
        isLoading = pageLoading,
        themeColor = pageThemeColor,
        fallbackColor = bg,
        enabled = isWebPage && !isFullScreen,
        lastScrollTimestampMs = { lastWebScrollMs.get() },
    )
    // Keep as State<Color> so the 220ms transition animates in drawBehind without recomposing BrowserScreen.
    val animatedStatusBarColorState = animateColorAsState(
        targetValue = if (isWebPage) sampledPageTopColor else bg,
        animationSpec = tween(durationMillis = 220),
        label = "pageTopStatusBarColor",
    )
    val targetLightStatusBars = sampledPageTopColor.luminance() > 0.5f
    val hostView = LocalView.current
    DisposableEffect(hostView, isWebPage, isFullScreen, targetLightStatusBars, defaultLightStatusBars) {
        if (isWebPage && !isFullScreen && !hostView.isInEditMode) {
            hostView.context.hostActivity()?.window?.let { window ->
                WindowCompat.getInsetsController(window, window.decorView)
                    .isAppearanceLightStatusBars = targetLightStatusBars
            }
        }
        onDispose {
            if (isWebPage && !hostView.isInEditMode) {
                hostView.context.hostActivity()?.window?.let { window ->
                    WindowCompat.getInsetsController(window, window.decorView)
                        .isAppearanceLightStatusBars = defaultLightStatusBars
                }
            }
        }
    }
    if (currentUrl == null) {
        Box(Modifier.fillMaxSize().background(bg))
        return
    }

    val browserBackdrop = rememberLayerBackdrop {
        drawRect(bg)
        drawContent()
    }
    RegisterAdvancedMaterialModalBackdrop(browserBackdrop)

    val tabStripPlacement = resolveTabStripPlacement(
        showTabStrip = tabStripEnabled && tabStripTabs.isNotEmpty(),
        isTablet = isTablet,
        toolbarPosition = toolbarPosition,
        isFullScreen = isFullScreen,
        toolbarHasFocus = viewModel.toolbarState.hasFocus,
    )
    val hasAttachedTabStrip = tabStripPlacement == TabStripPlacement.ABOVE_FLOATING_TOOLBAR ||
        tabStripPlacement == TabStripPlacement.ABOVE_TOP_TOOLBAR
    val dockedToToolbar = tabStripPlacement == TabStripPlacement.ABOVE_FLOATING_TOOLBAR
    val floatingToolbarHeight = totalFloatingToolbarHeight(
        compact = compactTabStrip,
        hasAttachedTabStrip = hasAttachedTabStrip,
        dockedToToolbar = dockedToToolbar,
    )
    val extraHomeBottomPadding = if (toolbarPosition == ToolbarPosition.BOTTOM && dockedToToolbar) {
        tabStripRowHeight(compactTabStrip, dockedToToolbar = true) + DockedTabStripSpacing
    } else {
        0.dp
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg),
    ) {
        HideOnScrollToolbar(
            toolbarState = viewModel.toolbarState,
            toolbarHeight = floatingToolbarHeight,
            contentBackdrop = browserBackdrop,
            hasGlassOverlay = (tabStripPlacement == TabStripPlacement.TOP_OVERLAY) ||
                viewModel.showFindInPage || showBlockerDialog || pageSummary != null,
            toolbar = { modifier ->
                Toolbar(
                    onTextCommit = { text -> viewModel.commitSearch(text, currentUrl.getMidoriSERPCategory()) },
                    modifier = modifier,
                    toolbarState = viewModel.toolbarState,
                    browserIcons = viewModel.browserIcons,
                    compact = compactTabStrip,
                    topStrip = if (hasAttachedTabStrip) {
                        {
                            BrowserTabStrip(
                                tabs = tabStripTabs,
                                selectedTabId = selectedTabSnapshot?.id,
                                browserIcons = viewModel.browserIcons,
                                onTabSelected = viewModel::selectTab,
                                onTabClosed = viewModel::closeTab,
                                onNewTab = { viewModel.openNewMidoriTab(private = private) },
                                compact = compactTabStrip,
                                dockedToToolbar = dockedToToolbar,
                            )
                        }
                    } else null,
                    beforeTextField = {
                        if (!readerModeStatus.isActive) {
                            AdBlockerAction(protectionEnabled = nativeBlockerState.level != BlockingLevel.OFF) {
                                showBlockerDialog = true
                            }
                        }
                    },
                    beforeTextFieldVisible = {
                        readerModeStatus.isActive ||
                            (!viewModel.toolbarState.hasFocus &&
                                currentUrl.isNotBlank() &&
                                !currentUrl.isMidoriUrl() &&
                                !viewModel.isNewTabUrl(currentUrl) &&
                                currentUrl != "about:blank")
                    },
                    pageEndAction = {
                        ReaderModeAction(
                            active = readerModeStatus.isActive,
                            onClick = {
                                if (readerModeStatus.isActive) {
                                    readerViewFeature?.hideReaderView()
                                } else {
                                    readerViewFeature?.showReaderView()
                                }
                            },
                        )
                    },
                    pageEndActionVisible = {
                        readerModeStatus.isAvailable || readerModeStatus.isActive
                    },
                    afterTextField = {
                        AfterActions(
                            navigateTo = navigateTo,
                            viewModel = viewModel,
                            appViewModel = appViewModel,
                            toolbarShortcut = appPrefs.toolbarShortcut,
                            compact = compactTabStrip,
                            onSummarize = {
                                viewModel.summarizeCurrentPage(
                                    onResult = { summary ->
                                        if (summary.isBlank()) {
                                            appViewModel.showSnackbar(context.getString(R.string.summary_unavailable))
                                        } else {
                                            pageSummary = summary
                                        }
                                    },
                                    onError = {
                                        appViewModel.showSnackbar(context.getString(R.string.summary_unavailable))
                                    },
                                )
                            },
                        )
                    },
                    afterTextFieldVisible = { !viewModel.toolbarState.hasFocus },
                    onMidoriIconClicked = { viewModel.goToHomepage() },
                    onSwipeUp = {
                        if (appPrefs.swipeToolbarToShowTabsEnabled) navigateTo(NavDestination.Tabs)
                    },
                    onSwipeDown = {
                        if (appPrefs.swipeToolbarToShowTabsEnabled) navigateTo(NavDestination.Tabs)
                    },
                    onSwipeLeft = {
                        if (appPrefs.swipeAddressBarToSwitchTabsEnabled) viewModel.switchTab(1)
                    },
                    onSwipeRight = {
                        if (appPrefs.swipeAddressBarToSwitchTabsEnabled) viewModel.switchTab(-1)
                    },
                )
            },
            overlay = {
                if (tabStripPlacement == TabStripPlacement.TOP_OVERLAY) {
                    BrowserTabStrip(
                        tabs = tabStripTabs,
                        selectedTabId = selectedTabSnapshot?.id,
                        browserIcons = viewModel.browserIcons,
                        onTabSelected = viewModel::selectTab,
                        onTabClosed = viewModel::closeTab,
                        onNewTab = { viewModel.openNewMidoriTab(private = private) },
                        compact = compactTabStrip,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 6.dp)
                            .zIndex(2f),
                    )
                }

                engineViewHolder?.let { ev ->
                    FindInPageFeature(
                        engineView = ev,
                        store = viewModel.store,
                        enabled = { !isFullScreen && viewModel.showFindInPage },
                        onDismiss = { viewModel.updateShowFindInPage(false) },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .zIndex(4f),
                    )
                }
            },
            engineView = engineViewHolder,
            modifier = Modifier.fillMaxSize(),
            isFullScreen = isFullScreen,
            lock = { viewModel.showFindInPage || nativeHome || privateHome || blankPage },
        ) { contentMod ->
            CompositionLocalProvider(LocalFindInPageHostedExternally provides true) {
                if (nativeHome) {
                    if (nativeHomeReady) {
                        GlobalFeatures(
                            appViewModel,
                            viewModel,
                            contextMenuGestureState,
                            onManageLogins = { navigateTo(NavDestination.SavedPasswords) },
                        )
                    }
                    val canGoBack by viewModel.canGoBackInPage.collectAsStateWithLifecycle()
                    BackHandler(enabled = canGoBack && !viewModel.toolbarState.hasFocus) {
                        viewModel.sessionUseCases.goBack()
                    }
                    key(selectedTabSnapshot?.id) {
                        NativeHomeScreen(
                            tabId = selectedTabSnapshot?.id,
                            onOpenUrl = viewModel::openHomeUrl,
                            onSelectTab = viewModel::selectTab,
                            onSwitchBrowsingMode = { switchBrowsingMode(true) },
                            onSearch = { viewModel.toolbarState.updateFocus(true) },
                            onFirstFrameDrawn = { tabId ->
                                nativeHomeReady = true
                                (context.applicationContext as MidoriApplication).onNativeHomeFrameDrawn()
                                context.activity?.reportFullyDrawn()
                                viewModel.prepareNativeHomeSession(tabId)
                            },
                            navigateTo = navigateTo,
                            extraBottomPadding = extraHomeBottomPadding,
                            modifier = contentMod,
                        )
                    }
                } else if (privateHome || blankPage) {
                    val canGoBack by viewModel.canGoBackInPage.collectAsStateWithLifecycle()
                    BackHandler(enabled = canGoBack && !viewModel.toolbarState.hasFocus) {
                        viewModel.sessionUseCases.goBack()
                    }
                    if (privateHome) {
                        HomePrivateBrowsing(
                            onSwitchBrowsingMode = { switchBrowsingMode(false) },
                            extraBottomPadding = extraHomeBottomPadding,
                            modifier = contentMod,
                        )
                    } else {
                        Box(
                            contentMod
                                .fillMaxSize()
                                .background(bg)
                                .testTag("native_blank_home"),
                        )
                    }
                } else {
                    GlobalFeatures(
                        appViewModel,
                        viewModel,
                        contextMenuGestureState,
                        onManageLogins = { navigateTo(NavDestination.SavedPasswords) },
                        engineView = engineViewHolder,
                        onScrollActivity = onWebScrollActivity,
                    )

                    Box(
                        modifier = contentMod
                            .fillMaxSize()
                            .drawBehind {
                                drawRect(if (isFullScreen) bg else animatedStatusBarColorState.value)
                            },
                    ) {
                        PullToRefreshBox(
                            onRefresh = { viewModel.reloadUrl() },
                            enabled = {
                                !isFullScreen && appPrefs.pullToRefreshEnabled &&
                                    engineViewHolder?.canScrollVerticallyUp() == false &&
                                    engineViewHolder?.getInputResultDetail()?.let {
                                        it.canOverscrollTop() &&
                                            it.canOverscrollLeft() &&
                                            it.canOverscrollRight()
                                    } == true
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .then(if (isFullScreen) Modifier else Modifier.statusBarsPadding()),
                        ) {
                            EngineView(
                                engine = viewModel.engine,
                                modifier = Modifier.fillMaxSize(),
                                contextMenuGestureState = contextMenuGestureState,
                            ) { engineView ->
                                engineViewHolder = engineView
                                EngineViewFeatures(engineView, viewModel)
                            }
                        }
                    }
                }
            }
        }
    }

    TeakAlertDialog(
        show = pageSummary != null,
        onDismissRequest = { pageSummary = null },
        miuixTitle = stringResource(R.string.summary_title),
        text = {
            Text(
                text = retainedSummary,
                color = colors.onSurface,
                fontSize = 14.5.sp,
                lineHeight = 22.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
            )
        },
        renderTextContentInMiuix = true,
        confirmButton = {
            TeakTextButton(
                onClick = { pageSummary = null },
                miuixText = stringResource(R.string.summary_done),
                primary = true,
                content = {},
            )
        },
    )

    MiuixBottomSheet(
        show = showBlockerDialog,
        title = stringResource(R.string.native_blocker_title),
        onDismissRequest = { showBlockerDialog = false },
        sheetHeight = SheetHeight.MEDIUM,
        contentFadeHeight = 8.dp,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(TeakContinuousCornerShape(22.dp))
                    .background(colors.surfaceContainer)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.adblock_site_domain),
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariantSummary,
                )
                Text(
                    text = currentUrl.toCleanHost().ifBlank { currentUrl },
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(R.string.native_blocker_blocked_count, nativeBlockerState.blockedCount),
                    fontSize = 13.5.sp,
                    color = colors.primary,
                    fontWeight = FontWeight.Medium,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(TeakContinuousCornerShape(22.dp))
                    .background(colors.surfaceContainer),
            ) {
                BlockingLevel.entries.forEachIndexed { index, level ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                            color = colors.dividerLine,
                        )
                    }
                    BlockingLevelRow(level, nativeBlockerState.level) {
                        viewModel.setNativeBlockerLevelForSite(level)
                        showBlockerDialog = false
                    }
                }
            }

            Text(
                text = stringResource(R.string.adblock_scope_note),
                fontSize = 12.5.sp,
                color = colors.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = 8.dp),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MiuixButton(
                    onClick = {
                        viewModel.setNativeBlockerLevelForSite(null)
                        showBlockerDialog = false
                    },
                    modifier = Modifier.weight(1f),
                    colors = MiuixButtonDefaults.buttonColors(
                        color = colors.surfaceVariant,
                        contentColor = colors.onSurface,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.adblock_default_level),
                        color = colors.onSurface,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
                MiuixButton(
                    onClick = { showBlockerDialog = false },
                    modifier = Modifier.weight(1f),
                    colors = MiuixButtonDefaults.buttonColorsPrimary(
                        color = colors.primary,
                        contentColor = colors.onPrimary,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.summary_done),
                        color = colors.onPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }

    BackHandler(enabled = readerModeStatus.isActive && !isFullScreen && !viewModel.toolbarState.hasFocus) {
        readerViewFeature?.onBackPressed()
    }
}

@Composable
private fun ReaderModeAction(
    active: Boolean,
    onClick: () -> Unit,
) {
    ToolbarAction(onClick = onClick) {
        Icon(
            painter = painterResource(
                if (active) {
                    iconsR.drawable.mozac_ic_reader_view_fill_24
                } else {
                    iconsR.drawable.mozac_ic_reader_view_24
                },
            ),
            contentDescription = stringResource(
                if (active) {
                    R.string.browser_reader_view_close
                } else {
                    R.string.browser_reader_view_open
                },
            ),
            modifier = Modifier.size(21.dp),
            tint = if (active) MiuixTheme.colorScheme.primary else LocalContentColor.current,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ToolbarAction(
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onLongClickLabel: String? = null,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .width(ToolbarActionWidth)
            .fillMaxHeight()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = onLongClickLabel,
                enabled = enabled,
                role = Role.Button,
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(
                    bounded = false,
                    radius = ToolbarActionRippleRadius,
                ),
            )
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
fun AfterActions(
    navigateTo: (NavDestination) -> Unit,
    viewModel: BrowserScreenViewModel,
    appViewModel: MidoriApplicationViewModel,
    toolbarShortcut: ToolbarShortcut,
    onSummarize: () -> Unit,
    compact: Boolean = false,
) {
    val buttonSize = if (compact) 42.dp else 44.dp
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToolbarShortcutAction(
            shortcut = toolbarShortcut,
            viewModel = viewModel,
            buttonSize = buttonSize,
            onSummarize = onSummarize,
            onEdit = { navigateTo(NavDestination.ToolbarShortcutSettings) },
        )
        TabsButton(navigateTo, viewModel, buttonSize)
        BrowserMenuButton(navigateTo, viewModel, appViewModel, buttonSize)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ToolbarShortcutAction(
    shortcut: ToolbarShortcut,
    viewModel: BrowserScreenViewModel,
    buttonSize: Dp,
    onSummarize: () -> Unit,
    onEdit: () -> Unit,
) {
    val context = LocalContext.current
    val (icon, label) = when (shortcut) {
        ToolbarShortcut.TOOLBAR_SHORTCUT_NEW_TAB -> R.drawable.icons_add_tab to R.string.shortcut_new_tab
        ToolbarShortcut.TOOLBAR_SHORTCUT_SHARE -> R.drawable.icons_share to R.string.shortcut_share
        ToolbarShortcut.TOOLBAR_SHORTCUT_BOOKMARK -> R.drawable.icons_add_bookmark to R.string.shortcut_bookmark
        ToolbarShortcut.TOOLBAR_SHORTCUT_HOMEPAGE -> R.drawable.icons_home to R.string.shortcut_homepage
        ToolbarShortcut.TOOLBAR_SHORTCUT_BACK -> R.drawable.icons_arrow_backward to R.string.shortcut_back
        ToolbarShortcut.TOOLBAR_SHORTCUT_SUMMARIZE -> R.drawable.icons_summarize to R.string.shortcut_summarize
        ToolbarShortcut.TOOLBAR_SHORTCUT_NONE, ToolbarShortcut.UNRECOGNIZED -> return
    }
    var showEditMenu by remember(shortcut) { mutableStateOf(false) }
    var anchorBounds by remember { mutableStateOf(Rect.Zero) }
    val capsuleShape = Capsule()
    val colors = MiuixTheme.colorScheme

    Box(
        modifier = Modifier
            .size(buttonSize)
            .onGloballyPositioned { anchorBounds = it.boundsInWindow() }
            .teakGlassControlShadow(capsuleShape)
            .testTag("toolbar_shortcut"),
    ) {
        TeakGlassSurface(
            modifier = Modifier.fillMaxSize(),
            shape = capsuleShape,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .combinedClickable(
                        onClick = {
                            when (shortcut) {
                                ToolbarShortcut.TOOLBAR_SHORTCUT_NEW_TAB -> viewModel.openNewMidoriTab()
                                ToolbarShortcut.TOOLBAR_SHORTCUT_SHARE -> viewModel.currentUrl.value
                                    ?.takeIf { it.isNotBlank() }?.let(context::share)
                                ToolbarShortcut.TOOLBAR_SHORTCUT_BOOKMARK -> viewModel.addBookmark()
                                ToolbarShortcut.TOOLBAR_SHORTCUT_HOMEPAGE -> viewModel.goToHomepage()
                                ToolbarShortcut.TOOLBAR_SHORTCUT_BACK -> viewModel.goBack()
                                ToolbarShortcut.TOOLBAR_SHORTCUT_SUMMARIZE -> onSummarize()
                                ToolbarShortcut.TOOLBAR_SHORTCUT_NONE, ToolbarShortcut.UNRECOGNIZED -> Unit
                            }
                        },
                        onLongClick = { showEditMenu = true },
                        onLongClickLabel = stringResource(R.string.edit),
                        role = Role.Button,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(icon),
                    contentDescription = stringResource(label),
                    tint = colors.onSurface,
                    modifier = Modifier.size(21.dp),
                )
            }
        }
    }

    TeakAnchoredGlassMenu(
        visible = showEditMenu,
        onDismiss = { showEditMenu = false },
        anchorInWindow = anchorBounds,
        minWidth = 172.dp,
    ) {
        GlassMenuActionRow(
            icon = R.drawable.icons_edit,
            label = stringResource(R.string.edit),
            onClick = {
                showEditMenu = false
                onEdit()
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TabsButton(
    navigateTo: (NavDestination) -> Unit,
    viewModel: BrowserScreenViewModel,
    buttonSize: Dp = 52.dp,
) {
    val tabCount by viewModel.tabCount.collectAsStateWithLifecycle()
    val tabsDescription = if (tabCount == 1) {
        stringResource(R.string.tab_tray_title_single)
    } else {
        stringResource(R.string.tab_tray_title, tabCount)
    }
    var showTabsMenu by remember { mutableStateOf(false) }
    var anchorBounds by remember { mutableStateOf(Rect.Zero) }
    val private = LocalMidoriTheme.current.private
    val badgeVisible = private && viewModel.toolbarState.visible
    val capsuleShape = Capsule()
    val colors = MiuixTheme.colorScheme

    Box(
        modifier = Modifier
            .semantics { contentDescription = tabsDescription }
            .size(buttonSize)
            .onGloballyPositioned { anchorBounds = it.boundsInWindow() }
            .teakGlassControlShadow(capsuleShape),
    ) {
        TeakGlassSurface(
            modifier = Modifier.fillMaxSize(),
            shape = capsuleShape,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .combinedClickable(
                        onClick = { navigateTo(NavDestination.Tabs) },
                        onLongClick = { showTabsMenu = true },
                        enabled = true,
                        role = Role.Button,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                BadgedBox(
                    badge = {
                        if (badgeVisible) {
                            Badge(
                                containerColor = colors.primary,
                                contentColor = colors.onPrimary,
                                modifier = Modifier
                                    .size(16.dp)
                                    .offset(x = (-3).dp, y = 2.dp)
                                    .border(1.dp, colors.surfaceContainer, CircleShape),
                            ) {
                                Icon(
                                    painterResource(R.drawable.icons_privacy_mask_small),
                                    contentDescription = stringResource(R.string.tab_tray_private_tabs),
                                )
                            }
                        }
                    },
                    modifier = Modifier.size(22.dp),
                ) {
                    TabCounter(tabCount)
                }
            }
        }
    }

    TeakAnchoredGlassMenu(
        visible = showTabsMenu,
        onDismiss = { showTabsMenu = false },
        anchorInWindow = anchorBounds,
        minWidth = 210.dp,
    ) {
        GlassMenuActionRow(
            icon = R.drawable.icons_add_tab,
            label = stringResource(id = R.string.browser_new_tab),
            onClick = {
                viewModel.openNewMidoriTab(false)
                showTabsMenu = false
            },
        )
        GlassMenuActionRow(
            icon = R.drawable.icons_privacy_mask,
            label = stringResource(id = R.string.browser_new_tab_private),
            onClick = {
                viewModel.openNewMidoriTab(true)
                showTabsMenu = false
            },
        )
    }
}

@Composable
fun BrowserMenuButton(
    navigateTo: (NavDestination) -> Unit,
    viewModel: BrowserScreenViewModel,
    appViewModel: MidoriApplicationViewModel,
    buttonSize: Dp = 52.dp,
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val colors = MiuixTheme.colorScheme
    Box {
        val selectedTab by viewModel.selectedTabSnapshot.collectAsStateWithLifecycle()
        var showMenu by rememberSaveable(selectedTab?.id) { mutableStateOf(false) }
        val menuFocus = remember { FocusRequester() }
        val windowFocused = LocalWindowInfo.current.isWindowFocused
        var restoreMenuFocus by remember(selectedTab?.id) { mutableStateOf(false) }
        LaunchedEffect(showMenu, restoreMenuFocus, windowFocused) {
            if (!showMenu && restoreMenuFocus && windowFocused) {
                withFrameNanos { }
                menuFocus.requestFocus()
                restoreMenuFocus = false
            }
        }

        TeakGlassIconButton(
            onClick = {
                viewModel.toolbarState.updateFocus(false)
                focusManager.clearFocus(force = true)
                keyboard?.hide()
                showMenu = true
            },
            size = buttonSize,
            modifier = Modifier
                .focusRequester(menuFocus)
                .focusProperties { canFocus = true }
                .testTag("browser_menu_button"),
        ) {
            Icon(
                painter = painterResource(id = R.drawable.icons_more_vertical),
                contentDescription = stringResource(R.string.nav_menu),
                tint = colors.onSurface,
                modifier = Modifier.size(21.dp),
            )
        }

        BrowserMenu(
            expanded = showMenu,
            onDismissRequest = {
                showMenu = false
                restoreMenuFocus = true
            },
            navigateTo = navigateTo,
            viewModel = viewModel,
            applicationViewModel = appViewModel,
        )
    }
}

@Composable
private fun GlassMenuActionRow(
    icon: Int,
    label: String,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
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
