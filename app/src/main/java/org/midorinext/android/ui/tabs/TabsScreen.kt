package org.midorinext.android.ui.tabs

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.DragInteraction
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.aritxonly.teak.common.chrome.TeakChromeDefaults
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import com.aritxonly.teak.common.chrome.TeakLargeTitle
import com.aritxonly.teak.common.chrome.TeakPageScaffold
import com.aritxonly.teak.common.chrome.TeakPageScrollState
import com.aritxonly.teak.common.chrome.TeakTopGlassButton
import com.aritxonly.teak.common.chrome.TrackTeakPageScroll
import com.aritxonly.teak.common.chrome.rememberTeakPageScrollState
import com.aritxonly.teak.common.material.TeakGlassButton
import com.aritxonly.teak.common.material.TeakGlassSurface
import com.aritxonly.teak.common.material.teakGlassControlShadow
import com.aritxonly.teak.common.modal.AlertDialog as TeakAlertDialog
import com.aritxonly.teak.common.modal.TeakAnchoredGlassMenu
import com.aritxonly.teak.common.modal.TextButton as TeakTextButton
import com.aritxonly.teak.common.navigation.TeakPagerTabs
import com.kyant.shapes.Capsule
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import mozilla.components.browser.icons.BrowserIcons
import mozilla.components.browser.state.state.SessionState
import mozilla.components.browser.state.state.TabSessionState
import org.midorinext.android.R
import org.midorinext.android.ext.toCleanHost
import org.midorinext.android.preferences.app.TabsViewOption
import org.midorinext.android.ui.MidoriApplicationViewModel
import org.midorinext.android.ui.sync.FirefoxSyncActions
import org.midorinext.android.ui.sync.FirefoxSyncUiState
import org.midorinext.android.ui.sync.LocalFirefoxSyncActions
import org.midorinext.android.ui.sync.LocalFirefoxSyncUiState
import org.midorinext.android.ui.sync.SyncedDeviceUi
import org.midorinext.android.ui.theme.LocalMidoriTheme
import org.midorinext.android.ui.theme.MidoriBrowserTheme
import org.midorinext.android.ui.widgets.EmptyPagePlaceholder
import org.midorinext.android.ui.widgets.UrlIcon
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val TabsCardShape = TeakContinuousCornerShape(22.dp)

@Composable
fun TabsScreen(
    onClose: () -> Unit = {},
    appViewModel: MidoriApplicationViewModel = hiltViewModel(),
    tabsViewModel: TabsScreenViewModel = hiltViewModel(),
    isCurrentDestination: Boolean = true,
    onPrivacyChanged: (Boolean) -> Unit = {},
    onOpenSync: () -> Unit = {},
) {
    val selectedTabIsPrivate by appViewModel.isPrivate.collectAsStateWithLifecycle()
    val tabs by tabsViewModel.tabs.collectAsStateWithLifecycle()
    val smartTabs by tabsViewModel.smartTabs.collectAsStateWithLifecycle()
    val tabsViewOption by tabsViewModel.tabsViewOption.collectAsStateWithLifecycle()
    val recentlyClosedCount by tabsViewModel.recentlyClosedCount.collectAsStateWithLifecycle()
    val restoreComplete by tabsViewModel.restoreComplete.collectAsStateWithLifecycle()
    val selectedTabId by tabsViewModel.selectedTabId.collectAsStateWithLifecycle()
    val syncState = LocalFirefoxSyncUiState.current
    val syncActions = LocalFirefoxSyncActions.current

    var uiState by rememberSaveable(stateSaver = TabsUiStateSaver) {
        mutableStateOf(
            TabsUiState(
                page = if (selectedTabIsPrivate) TabsPage.PRIVATE else TabsPage.NORMAL,
            ),
        )
    }
    var pageInitialized by rememberSaveable { mutableStateOf(false) }
    val private = uiState.page.isPrivate
    val selection = uiState.mode as? TabsMode.Selecting
    val selectionMode = selection != null
    val selectedTabIds = selection?.tabIds.orEmpty()
    val selectionTargetGroupId = selection?.targetGroupId
    val searchQuery = (uiState.mode as? TabsMode.Searching)?.query.orEmpty()
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var expandedGroupId by rememberSaveable { mutableStateOf<String?>(null) }

    val dispatch: (TabsUiAction) -> Unit = { action ->
        val nextState = uiState.reduce(action)
        if (uiState.mode is TabsMode.Searching && nextState.mode !is TabsMode.Searching) {
            focusManager.clearFocus()
            keyboard?.hide()
        }
        if (nextState.page != uiState.page) {
            expandedGroupId = null
            onPrivacyChanged(nextState.page.isPrivate)
        }
        uiState = nextState
    }
    SideEffect {
        if (isCurrentDestination) onPrivacyChanged(private)
    }

    var groupBeingEdited by remember { mutableStateOf<SmartTabGroup?>(null) }
    var groupBeingDeleted by remember { mutableStateOf<SmartTabGroup?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(smartTabs?.groups) {
        val id = expandedGroupId
        if (id != null && smartTabs?.groups?.none { it.id == id } == true) expandedGroupId = null
    }
    var groupingSnackbarJob by remember { mutableStateOf<Job?>(null) }
    val defaultGroupName = stringResource(R.string.tabs_default_group_name)
    val groupCreatedString = stringResource(R.string.tabs_group_created)
    val groupUngroupedString = stringResource(R.string.tabs_group_ungrouped)
    val groupFailedString = stringResource(R.string.tabs_group_failed)
    val undoString = stringResource(R.string.tabs_group_undo)
    val tabsAddedToGroupString = stringResource(R.string.browser_tabs_added_to_group)
    val noTabsGroupedString = stringResource(id = R.string.browser_no_tabs_grouped)
    val tabGroupDeletedString = stringResource(id = R.string.browser_tab_group_deleted)
    val tabRemovedFromGroupString = stringResource(id = R.string.browser_tab_removed_from_group)
    val tabsClosedString = stringResource(R.string.browser_tabs_closed)
    val zapDoneString = stringResource(id = R.string.cleardata_done)

    fun showGroupingUndo(change: TabGroupingChange, message: String) {
        groupingSnackbarJob?.cancel()
        groupingSnackbarJob = scope.launch {
            val result = appViewModel.snackbarHostState.showSnackbar(
                message,
                actionLabel = undoString,
                withDismissAction = false,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                tabsViewModel.undoGrouping(change)
                if (expandedGroupId == change.groupId) expandedGroupId = null
            }
        }
    }

    val dropTabs: (Set<String>, TabDropTarget) -> Unit = { tabIds, target ->
        scope.launch {
            try {
                tabsViewModel.dropTabs(tabIds, target, defaultGroupName)?.let { change ->
                    expandedGroupId = change.groupId
                    dispatch(TabsUiAction.ExitTransientMode)
                    val added = change.after.first { it.id == change.groupId }.tabIdsCount -
                        (change.before.firstOrNull { it.id == change.groupId }?.tabIdsCount ?: 0)
                    showGroupingUndo(
                        change,
                        if (target is TabDropTarget.Tab) groupCreatedString else tabsAddedToGroupString.format(added),
                    )
                }
            } catch (_: IOException) {
                appViewModel.showSnackbar(groupFailedString)
            }
        }
    }

    val resolvedTabsViewOption = when (tabsViewOption) {
        TabsViewOption.CAROUSEL -> TabsViewOption.CAROUSEL
        TabsViewOption.LIST -> TabsViewOption.LIST
        else -> TabsViewOption.GRID
    }

    val normalTabsCount = tabs.count { !it.content.private }
    val privateTabsCount = tabs.size - normalTabsCount
    val syncedTabsCount = remember(syncState.syncedDevices) {
        syncState.syncedDevices.sumOf { it.tabs.size }
    }

    LaunchedEffect(restoreComplete, selectedTabId, tabs) {
        if (restoreComplete && !pageInitialized) {
            val restoredSelectionIsPrivate = tabs
                .firstOrNull { tab -> tab.id == selectedTabId }
                ?.content
                ?.private
                ?: selectedTabIsPrivate
            dispatch(
                TabsUiAction.SelectPage(
                    if (restoredSelectionIsPrivate) TabsPage.PRIVATE else TabsPage.NORMAL,
                ),
            )
            pageInitialized = true
        }
    }
    LaunchedEffect(restoreComplete, tabs, smartTabs, uiState) {
        if (!restoreComplete) return@LaunchedEffect
        val mode = uiState.mode as? TabsMode.Selecting ?: return@LaunchedEffect
        val validIds = tabs.filter { it.content.private == private }.mapTo(hashSetOf()) { it.id }
        if (mode.targetGroupId != null && smartTabs?.groups?.none { it.id == mode.targetGroupId } == true) {
            dispatch(TabsUiAction.ExitTransientMode)
        } else if (!validIds.containsAll(mode.tabIds)) {
            uiState = uiState.copy(mode = mode.copy(tabIds = mode.tabIds.intersect(validIds)))
        }
    }

    val openIndividualTab: (Boolean) -> Unit = { privateTab ->
        dispatch(TabsUiAction.ExitTransientMode)
        tabsViewModel.openNewTab(privateTab)
        onClose()
    }

    val finishWithReplacementTab: (String?) -> Unit = { replacementTabId ->
        if (replacementTabId != null) {
            dispatch(TabsUiAction.ExitTransientMode)
            scope.launch {
                tabsViewModel.awaitTabAdded(replacementTabId)
                onClose()
            }
        }
    }

    BackHandler(
        enabled = (expandedGroupId != null || uiState.mode !is TabsMode.Browsing) &&
            WindowInsets.ime.getBottom(LocalDensity.current) == 0 &&
            groupBeingEdited == null &&
            groupBeingDeleted == null,
    ) {
        if (uiState.mode !is TabsMode.Browsing) dispatch(TabsUiAction.ExitTransientMode)
        else expandedGroupId = null
    }

    MidoriBrowserTheme(
        darkTheme = LocalMidoriTheme.current.dark,
        privacy = private,
        updateSystemBars = isCurrentDestination,
    ) {
        val colors = MiuixTheme.colorScheme
        val pageScrollState = rememberTeakPageScrollState()

        val screenTitle = when (val mode = uiState.mode) {
            is TabsMode.Selecting -> stringResource(R.string.browser_group_tabs_selected, mode.tabIds.size)
            is TabsMode.Searching -> stringResource(R.string.browser_search_tabs)
            TabsMode.Browsing -> when (uiState.page) {
                TabsPage.NORMAL -> stringResource(R.string.hyperfox_b_tabs_title_normal)
                TabsPage.PRIVATE -> stringResource(R.string.hyperfox_b_tabs_title_private)
                TabsPage.SYNCED -> stringResource(R.string.hyperfox_b_tabs_title_synced)
            }
        }
        val screenSubtitle = when (uiState.page) {
            TabsPage.NORMAL -> stringResource(R.string.hyperfox_b_tabs_count_subtitle, normalTabsCount)
            TabsPage.PRIVATE -> stringResource(R.string.hyperfox_b_tabs_count_subtitle, privateTabsCount)
            TabsPage.SYNCED -> if (syncState.signedIn) {
                stringResource(R.string.hyperfox_b_tabs_count_subtitle, syncedTabsCount)
            } else null
        }

        val segmentLabels = listOf(
            stringResource(R.string.hyperfox_b_tabs_segment_normal),
            stringResource(R.string.hyperfox_b_tabs_segment_private),
            stringResource(R.string.hyperfox_b_tabs_segment_synced),
        )

        val handleBack: () -> Unit = {
            when {
                uiState.mode !is TabsMode.Browsing -> dispatch(TabsUiAction.ExitTransientMode)
                expandedGroupId != null -> expandedGroupId = null
                else -> onClose()
            }
        }

        val pageHeader: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TeakLargeTitle(
                    title = screenTitle,
                    subtitle = screenSubtitle,
                    pageState = pageScrollState,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                ) {
                    // Inside TeakPageScaffold's recorded backdrop: always use plain = true, backdrop = null.
                    TeakPagerTabs(
                        options = segmentLabels,
                        selected = TabsPage.entries.indexOf(uiState.page).coerceIn(0, segmentLabels.lastIndex),
                        onSelect = { index ->
                            val targetPage = TabsPage.entries[index]
                            if (targetPage != uiState.page) {
                                dispatch(TabsUiAction.SelectPage(targetPage))
                            }
                        },
                        itemWidth = 84.dp,
                        plain = true,
                        backdrop = null,
                    )
                }

                if (uiState.mode is TabsMode.Searching) {
                    val searchFocus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { searchFocus.requestFocus() }
                    MiuixTextField(
                        value = searchQuery,
                        onValueChange = { query -> dispatch(TabsUiAction.UpdateSearch(query)) },
                        label = stringResource(R.string.browser_search_tabs_hint),
                        singleLine = true,
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.icons_search),
                                contentDescription = null,
                                tint = colors.onSurfaceVariantSummary,
                                modifier = Modifier
                                    .padding(start = 12.dp, end = 6.dp)
                                    .size(18.dp),
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { dispatch(TabsUiAction.ExitTransientMode) }) {
                                Icon(
                                    painter = painterResource(R.drawable.icons_close),
                                    contentDescription = stringResource(R.string.browser_close_tab_search),
                                    tint = colors.onSurfaceVariantSummary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(searchFocus),
                    )
                }

                if (!restoreComplete || smartTabs == null || tabsViewOption == null) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(Capsule()),
                        color = colors.primary,
                        trackColor = colors.surfaceVariant,
                    )
                }
            }
        }

        TabThumbnailCacheProvider(private) {
            TeakPageScaffold(
                title = screenTitle,
                onBack = handleBack,
                showBackButton = true,
                pageState = pageScrollState,
                limitContentWidth = false,
                backgroundColor = colors.background,
                modifier = Modifier.testTag("tabs_screen"),
                topBarActions = {
                    when {
                        selectionMode -> {
                            TabsSelectionGlassMenu(
                                groups = if (private) emptyList() else smartTabs?.groups.orEmpty(),
                                selectedCount = selectedTabIds.size,
                                onSelectAll = {
                                    dispatch(
                                        TabsUiAction.BeginSelection(
                                            tabIds = tabs.filter { it.content.private == private }
                                                .mapTo(linkedSetOf()) { it.id },
                                        ),
                                    )
                                },
                                onDeselectAll = { dispatch(TabsUiAction.BeginSelection()) },
                                onMoveToGroup = { dropTabs(selectedTabIds, TabDropTarget.Group(it.id)) },
                            )
                        }
                        uiState.page == TabsPage.SYNCED -> {
                            if (syncState.signedIn) {
                                TeakTopGlassButton(onClick = { syncActions.refreshSyncedTabs() }) {
                                    Icon(
                                        painter = painterResource(R.drawable.icons_reload),
                                        contentDescription = stringResource(R.string.hyperfox_b_tabs_synced_refresh),
                                        tint = colors.onSurface,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            TeakTopGlassButton(onClick = onOpenSync) {
                                Icon(
                                    painter = painterResource(R.drawable.icons_settings),
                                    contentDescription = stringResource(R.string.hyperfox_b_tabs_synced_manage_action),
                                    tint = colors.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        else -> {
                            TeakTopGlassButton(onClick = { dispatch(TabsUiAction.ToggleSearch) }) {
                                Icon(
                                    painter = painterResource(R.drawable.icons_search),
                                    contentDescription = stringResource(R.string.browser_search_tabs),
                                    tint = colors.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            TeakTopGlassButton(
                                onClick = {
                                    appViewModel.zap(from = "Tabs") { success ->
                                        if (success) {
                                            appViewModel.showSnackbar(zapDoneString)
                                            openIndividualTab(private)
                                        }
                                    }
                                },
                            ) {
                                Icon(
                                    painter = painterResource(LocalMidoriTheme.current.icons.zap),
                                    contentDescription = stringResource(R.string.erase),
                                    tint = colors.onSurface,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                },
                overlay = {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            selectionMode -> {
                                FloatingGlassActionCapsule {
                                    SmartTabsActionBar(
                                        private = private,
                                        addingToGroup = selectionTargetGroupId != null,
                                        selectedTabsCount = selectedTabIds.size,
                                        onCloseSelected = {
                                            val result = tabsViewModel.removeSelectedTabs(selectedTabIds, private)
                                            if (result.closedCount > 0) {
                                                appViewModel.showTabClosureSnackbar(tabsClosedString)
                                            }
                                            dispatch(TabsUiAction.ExitTransientMode)
                                            finishWithReplacementTab(result.replacementTabId)
                                        },
                                        onGroupTabs = {
                                            val targetGroupId = selectionTargetGroupId
                                            if (targetGroupId == null) {
                                                val target = selectedTabIds.firstOrNull()
                                                if (target != null) scope.launch {
                                                    tabsViewModel.dropTabs(
                                                        selectedTabIds - target,
                                                        TabDropTarget.Tab(target),
                                                        defaultGroupName,
                                                    )?.let { change ->
                                                        expandedGroupId = change.groupId
                                                        dispatch(TabsUiAction.ExitTransientMode)
                                                        showGroupingUndo(change, groupCreatedString)
                                                    }
                                                }
                                            } else {
                                                val addedCount = tabsViewModel.addTabsToGroup(targetGroupId, selectedTabIds)
                                                appViewModel.showSnackbar(
                                                    if (addedCount > 0) tabsAddedToGroupString.format(addedCount)
                                                    else noTabsGroupedString,
                                                )
                                                if (addedCount > 0) dispatch(TabsUiAction.ExitTransientMode)
                                            }
                                        },
                                        onCancelTabSelection = { dispatch(TabsUiAction.ExitTransientMode) },
                                    )
                                }
                            }
                            uiState.page == TabsPage.SYNCED -> {
                                SyncedBottomDock(
                                    signedIn = syncState.signedIn,
                                    onRefresh = { syncActions.refreshSyncedTabs() },
                                    onOpenSync = onOpenSync,
                                )
                            }
                            else -> {
                                TabsBottomGlassDock(
                                    private = private,
                                    tabsViewOption = resolvedTabsViewOption,
                                    viewSwitchEnabled = tabsViewOption != null,
                                    canReopenClosed = !private && recentlyClosedCount > 0,
                                    hasTabs = if (private) privateTabsCount > 0 else normalTabsCount > 0,
                                    onCycleView = tabsViewModel::cycleTabsViewOption,
                                    onReopenClosed = { if (tabsViewModel.reopenRecentlyClosed()) onClose() },
                                    onNewTab = { openIndividualTab(private) },
                                    onSelectTabs = { dispatch(TabsUiAction.BeginSelection()) },
                                    onRemoveTabs = {
                                        val replacementTabId = tabsViewModel.removeTabs(private)
                                        appViewModel.showTabClosureSnackbar(tabsClosedString)
                                        dispatch(TabsUiAction.ExitTransientMode)
                                        finishWithReplacementTab(replacementTabId)
                                    },
                                )
                            }
                        }
                    }
                },
            ) {
                if (uiState.page == TabsPage.SYNCED) {
                    SyncedTabsContent(
                        syncState = syncState,
                        syncActions = syncActions,
                        browserIcons = tabsViewModel.browserIcons,
                        pageState = pageScrollState,
                        pageHeader = pageHeader,
                        onOpenSync = onOpenSync,
                        onOpenTab = { url ->
                            syncActions.openSyncedTab(url)
                            onClose()
                        },
                    )
                } else {
                    val readyTabs = smartTabs
                    if (restoreComplete && pageInitialized && readyTabs != null && tabsViewOption != null) {
                        AnimatedTabList(
                            smartTabs = readyTabs,
                            page = uiState.page,
                            searchActive = uiState.mode is TabsMode.Searching,
                            searchQuery = searchQuery,
                            onClose = onClose,
                            onReplacementTabOpened = finishWithReplacementTab,
                            appViewModel = appViewModel,
                            tabsViewModel = tabsViewModel,
                            selectedTabId = selectedTabId,
                            tabsViewOption = resolvedTabsViewOption,
                            selectionMode = selectionMode,
                            selectedTabIds = selectedTabIds,
                            selectionTargetGroupId = selectionTargetGroupId,
                            onTabSelectionChange = { tabId -> dispatch(TabsUiAction.ToggleTabSelection(tabId)) },
                            onEditGroup = { groupBeingEdited = it },
                            onAddTabsToGroup = { group -> dispatch(TabsUiAction.BeginSelection(targetGroupId = group.id)) },
                            onDeleteGroup = { groupBeingDeleted = it },
                            onOpenGroup = { expandedGroupId = it.id },
                            expandedGroupId = expandedGroupId,
                            onCollapseGroup = { expandedGroupId = null },
                            onNewTabInGroup = { tabsViewModel.openNewTabInGroup(it.id) },
                            onSelectGroup = { group ->
                                if (selectionMode) {
                                    val ids = if (group.tabIds.all { it in selectedTabIds }) selectedTabIds - group.tabIds
                                    else selectedTabIds + group.tabIds
                                    dispatch(TabsUiAction.BeginSelection(tabIds = ids))
                                } else {
                                    dispatch(TabsUiAction.BeginSelection(tabIds = group.tabIds))
                                }
                            },
                            onUngroup = { group ->
                                scope.launch {
                                    tabsViewModel.ungroup(group.id)?.let { change ->
                                        expandedGroupId = null
                                        dispatch(TabsUiAction.ExitTransientMode)
                                        showGroupingUndo(change, groupUngroupedString)
                                    }
                                }
                            },
                            onDragMoving = { dispatch(TabsUiAction.ExitTransientMode) },
                            onStartSelection = { dispatch(TabsUiAction.BeginSelection()) },
                            onTabsDropped = dropTabs,
                            onRemoveTabFromGroup = { groupId, tabId ->
                                if (tabsViewModel.removeTabFromGroup(groupId, tabId)) {
                                    appViewModel.showSnackbar(tabRemovedFromGroupString)
                                }
                            },
                            onTabLongPressed = { tab ->
                                dispatch(TabsUiAction.BeginSelection(tabIds = setOf(tab.id)))
                            },
                            pageHeader = pageHeader,
                            pageState = pageScrollState,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
                                        TeakChromeDefaults.ContentTopPadding,
                                ),
                        ) {
                            pageHeader()
                        }
                    }
                }
            }
        }

        groupBeingEdited?.let { group ->
            EditTabGroupDialog(
                group = group,
                onDismiss = { groupBeingEdited = null },
                onSave = { name, color ->
                    tabsViewModel.renameGroup(group.id, name)
                    tabsViewModel.updateGroupColor(group.id, color)
                    groupBeingEdited = null
                },
            )
        }

        groupBeingDeleted?.let { group ->
            TeakAlertDialog(
                show = true,
                onDismissRequest = { groupBeingDeleted = null },
                miuixTitle = stringResource(R.string.browser_delete_tab_group),
                miuixSummary = stringResource(R.string.browser_delete_tab_group_message, group.name, group.tabs.size),
                confirmButton = {
                    TeakTextButton(
                        onClick = {
                            val result = tabsViewModel.deleteGroup(group.id)
                            if (result.closedCount > 0) {
                                appViewModel.showSnackbar(tabGroupDeletedString.format(result.closedCount))
                            }
                            if (expandedGroupId == group.id) expandedGroupId = null
                            groupBeingDeleted = null
                            finishWithReplacementTab(result.replacementTabId)
                        },
                        miuixText = stringResource(R.string.browser_delete_tab_group),
                        destructive = true,
                        content = {},
                    )
                },
                dismissButton = {
                    TeakTextButton(
                        onClick = { groupBeingDeleted = null },
                        miuixText = stringResource(R.string.browser_cancel_selection),
                        content = {},
                    )
                },
            )
        }
    }
}

@Composable
private fun FloatingGlassActionCapsule(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val shape = Capsule()
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .teakGlassControlShadow(shape),
    ) {
        TeakGlassSurface(
            modifier = Modifier.fillMaxSize(),
            shape = shape,
        ) {
            content()
        }
    }
}

@Composable
private fun TabsBottomGlassDock(
    private: Boolean,
    tabsViewOption: TabsViewOption,
    viewSwitchEnabled: Boolean,
    canReopenClosed: Boolean,
    hasTabs: Boolean,
    onCycleView: () -> Unit,
    onReopenClosed: () -> Unit,
    onNewTab: () -> Unit,
    onSelectTabs: () -> Unit,
    onRemoveTabs: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val capsuleShape = Capsule()
    var showMoreMenu by remember { mutableStateOf(false) }
    var moreAnchor by remember { mutableStateOf(Rect.Zero) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Left glass pill: view layout switcher + reopen recently closed tab
        Box(
            modifier = Modifier
                .height(52.dp)
                .teakGlassControlShadow(capsuleShape),
        ) {
            TeakGlassSurface(
                modifier = Modifier.height(52.dp),
                shape = capsuleShape,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    TabsLayoutButton(
                        tabsViewOption = tabsViewOption,
                        onCycleTabsView = onCycleView,
                        enabled = viewSwitchEnabled,
                    )
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(enabled = canReopenClosed, role = Role.Button, onClick = onReopenClosed),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.icons_history),
                            contentDescription = stringResource(R.string.browser_reopen_closed_tab),
                            tint = if (canReopenClosed) colors.onSurface else colors.disabledOnSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        // Center prominent liquid-glass New Tab button (automatically orange or private purple)
        TeakGlassButton(
            onClick = onNewTab,
            prominent = true,
            capsule = true,
            minHeight = 52.dp,
            insideMargin = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
            modifier = Modifier.testTag("tabs_new_tab"),
        ) {
            Icon(
                painter = painterResource(mozilla.components.ui.icons.R.drawable.mozac_ic_plus_24),
                contentDescription = stringResource(if (private) R.string.browser_new_tab_private else R.string.browser_new_tab),
                tint = colors.onPrimary,
                modifier = Modifier.size(24.dp),
            )
        }

        // Right circular glass More menu button
        Box(
            modifier = Modifier
                .size(52.dp)
                .onGloballyPositioned { moreAnchor = it.boundsInWindow() }
                .teakGlassControlShadow(capsuleShape),
        ) {
            TeakGlassSurface(
                modifier = Modifier.fillMaxSize(),
                shape = capsuleShape,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(role = Role.Button) { showMoreMenu = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.icons_more_vertical),
                        contentDescription = stringResource(R.string.menu_more_options),
                        tint = colors.onSurface,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        }
    }

    TeakAnchoredGlassMenu(
        visible = showMoreMenu,
        onDismiss = { showMoreMenu = false },
        anchorInWindow = moreAnchor,
        minWidth = 200.dp,
    ) {
        TabsGlassMenuItem(
            label = stringResource(R.string.tab_tray_select_tabs),
            icon = R.drawable.icons_checkbox_unchecked,
            enabled = hasTabs,
            onClick = {
                showMoreMenu = false
                onSelectTabs()
            },
        )
        TabsGlassMenuItem(
            label = stringResource(
                if (private) R.string.browser_close_private_tabs else R.string.browser_close_all_tabs,
            ),
            icon = R.drawable.icons_close,
            enabled = hasTabs,
            destructive = true,
            onClick = {
                showMoreMenu = false
                onRemoveTabs()
            },
        )
    }
}

@Composable
private fun SyncedBottomDock(
    signedIn: Boolean,
    onRefresh: () -> Unit,
    onOpenSync: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val capsuleShape = Capsule()
    Box(
        modifier = Modifier
            .height(52.dp)
            .teakGlassControlShadow(capsuleShape),
    ) {
        TeakGlassSurface(
            modifier = Modifier.height(52.dp),
            shape = capsuleShape,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (signedIn) {
                    Row(
                        modifier = Modifier
                            .clip(capsuleShape)
                            .clickable(role = Role.Button, onClick = onRefresh)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.icons_reload),
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.hyperfox_b_tabs_synced_refresh),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurface,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .clip(capsuleShape)
                        .clickable(role = Role.Button, onClick = onOpenSync)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.icons_settings),
                        contentDescription = null,
                        tint = colors.onSurfaceVariantSummary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.hyperfox_b_tabs_synced_manage_action),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun SyncedTabsContent(
    syncState: FirefoxSyncUiState,
    syncActions: FirefoxSyncActions,
    browserIcons: BrowserIcons,
    pageState: TeakPageScrollState,
    pageHeader: @Composable () -> Unit,
    onOpenSync: () -> Unit,
    onOpenTab: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val listState = rememberLazyListState()
    TrackTeakPageScroll(listState, pageState)
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("tabs_synced_list"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = statusBarTop + TeakChromeDefaults.ContentTopPadding,
            bottom = navBarBottom + 116.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "synced_header") {
            pageHeader()
        }

        if (!syncState.signedIn) {
            item(key = "synced_sign_in_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(TabsCardShape)
                        .background(colors.surfaceContainer)
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(colors.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.icons_account),
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.hyperfox_b_tabs_synced_sign_in_title),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = stringResource(R.string.hyperfox_b_tabs_synced_sign_in_desc),
                        fontSize = 13.5.sp,
                        color = colors.onSurfaceVariantSummary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    MiuixButton(
                        onClick = { syncActions.signInWithWeb() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = MiuixButtonDefaults.buttonColorsPrimary(
                            color = colors.primary,
                            contentColor = colors.onPrimary,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.hyperfox_b_tabs_synced_sign_in_action),
                            color = colors.onPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    MiuixButton(
                        onClick = onOpenSync,
                        modifier = Modifier.fillMaxWidth(),
                        colors = MiuixButtonDefaults.buttonColors(
                            color = colors.surfaceVariant,
                            contentColor = colors.onSurface,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.hyperfox_b_tabs_synced_manage_action),
                            color = colors.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        } else {
            if (syncState.needsReauth) {
                item(key = "synced_reauth_card") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(TabsCardShape)
                            .background(colors.surfaceContainer)
                            .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f), TabsCardShape)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.hyperfox_b_tabs_synced_reauth_title),
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            text = stringResource(R.string.hyperfox_b_tabs_synced_reauth_desc),
                            fontSize = 13.sp,
                            color = colors.onSurfaceVariantSummary,
                        )
                        MiuixButton(
                            onClick = { syncActions.signInWithWeb() },
                            modifier = Modifier.fillMaxWidth(),
                            colors = MiuixButtonDefaults.buttonColorsPrimary(
                                color = colors.primary,
                                contentColor = colors.onPrimary,
                            ),
                        ) {
                            Text(
                                text = stringResource(R.string.hyperfox_b_tabs_synced_sign_in_action),
                                color = colors.onPrimary,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            item(key = "synced_account_bar") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(TabsCardShape)
                        .background(colors.surfaceContainer)
                        .clickable(role = Role.Button, onClick = onOpenSync)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    val displayName = syncState.displayName.ifBlank { syncState.email }.ifBlank {
                        stringResource(R.string.hyperfox_b_sync_title)
                    }
                    var avatarLoaded by remember(syncState.avatarUrl) { mutableStateOf(false) }
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(colors.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (!avatarLoaded) {
                            Text(
                                text = displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "F",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.primary,
                            )
                        }
                        if (!syncState.avatarUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = syncState.avatarUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                onSuccess = { avatarLoaded = true },
                                onError = { avatarLoaded = false },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = syncState.displayName.ifBlank { syncState.email }.ifBlank {
                                stringResource(R.string.hyperfox_b_sync_title)
                            },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (syncState.syncing) {
                                stringResource(R.string.hyperfox_b_sync_syncing)
                            } else {
                                stringResource(R.string.hyperfox_b_tabs_synced_just_now)
                            },
                            fontSize = 12.5.sp,
                            color = if (syncState.syncing) colors.primary else colors.onSurfaceVariantSummary,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(Capsule())
                            .background(colors.surfaceVariant)
                            .clickable(role = Role.Button) { syncActions.refreshSyncedTabs() }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.icons_reload),
                            contentDescription = stringResource(R.string.hyperfox_b_tabs_synced_refresh),
                            tint = colors.onSurface,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            if (syncState.syncedDevices.isEmpty()) {
                item(key = "synced_empty_card") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(TabsCardShape)
                            .background(colors.surfaceContainer)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.hyperfox_b_tabs_synced_empty_title),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = stringResource(R.string.hyperfox_b_tabs_synced_empty_desc),
                            fontSize = 13.5.sp,
                            color = colors.onSurfaceVariantSummary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        MiuixButton(
                            onClick = { syncActions.refreshSyncedTabs() },
                            colors = MiuixButtonDefaults.buttonColors(
                                color = colors.surfaceVariant,
                                contentColor = colors.onSurface,
                            ),
                        ) {
                            Text(
                                text = stringResource(R.string.hyperfox_b_tabs_synced_refresh),
                                color = colors.onSurface,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
            } else {
                syncState.syncedDevices.forEach { device ->
                    item(key = "synced_device_${device.id}") {
                        SyncedDeviceCard(
                            device = device,
                            browserIcons = browserIcons,
                            onOpenTab = onOpenTab,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncedDeviceCard(
    device: SyncedDeviceUi,
    browserIcons: BrowserIcons,
    onOpenTab: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val deviceTypeLabel = when (device.type.lowercase()) {
        "desktop" -> stringResource(R.string.hyperfox_b_tabs_synced_device_desktop)
        "tablet" -> stringResource(R.string.hyperfox_b_tabs_synced_device_tablet)
        else -> stringResource(R.string.hyperfox_b_tabs_synced_device_mobile)
    }
    val deviceIcon = if (device.type.equals("desktop", ignoreCase = true)) {
        R.drawable.icons_laptop
    } else {
        R.drawable.icons_internet
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(TabsCardShape)
            .background(colors.surfaceContainer),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(TeakContinuousCornerShape(10.dp))
                    .background(colors.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(deviceIcon),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = device.name,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = deviceTypeLabel,
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariantSummary,
                )
            }
            Box(
                modifier = Modifier
                    .clip(Capsule())
                    .background(colors.surfaceVariant)
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            ) {
                Text(
                    text = stringResource(R.string.hyperfox_b_tabs_synced_device_tabs, device.tabs.size),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurfaceVariantSummary,
                )
            }
        }

        device.tabs.forEachIndexed { index, tab ->
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 0.5.dp,
                color = colors.dividerLine,
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { onOpenTab(tab.url) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(TeakContinuousCornerShape(8.dp))
                        .background(colors.surfaceVariant),
                    contentAlignment = Alignment.Center,
                ) {
                    if (!tab.iconUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = tab.iconUrl,
                            contentDescription = null,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp)),
                        )
                    } else {
                        UrlIcon(
                            browserIcons = browserIcons,
                            url = tab.url,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(RoundedCornerShape(6.dp)),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = tab.title.ifBlank { tab.url.toCleanHost() },
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = tab.url.toCleanHost().ifBlank { tab.url },
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun SmartTabsActionBar(
    private: Boolean,
    addingToGroup: Boolean,
    selectedTabsCount: Int,
    onGroupTabs: () -> Unit,
    onCloseSelected: () -> Unit,
    onCancelTabSelection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp),
    ) {
        TextButton(onClick = onCancelTabSelection, modifier = Modifier.heightIn(min = 44.dp)) {
            Text(stringResource(R.string.tab_tray_done), color = colors.onSurface)
        }
        if (!private) {
            val enabled = if (addingToGroup) selectedTabsCount >= 1 else selectedTabsCount >= 2
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(Capsule())
                    .background(if (enabled) colors.primary else colors.surfaceVariant)
                    .clickable(enabled = enabled, role = Role.Button, onClick = onGroupTabs)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        painterResource(R.drawable.icons_folder_add),
                        contentDescription = null,
                        tint = if (enabled) colors.onPrimary else colors.disabledOnSurface,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(if (addingToGroup) R.string.browser_add_to_group else R.string.browser_group_tabs),
                        color = if (enabled) colors.onPrimary else colors.disabledOnSurface,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            Spacer(Modifier.weight(1f))
        }
        IconButton(onClick = onCloseSelected, enabled = selectedTabsCount > 0) {
            Icon(
                painterResource(R.drawable.icons_close),
                stringResource(R.string.tab_tray_close_selected),
                tint = if (selectedTabsCount > 0) MaterialTheme.colorScheme.error else colors.disabledOnSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun EditTabGroupDialog(
    group: SmartTabGroup,
    onDismiss: () -> Unit,
    onSave: (String, TabGroupColor) -> Unit,
) {
    var name by remember(group.id) { mutableStateOf(group.name) }
    var color by remember(group.id) { mutableStateOf(group.color) }

    TeakAlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        miuixTitle = stringResource(R.string.browser_edit_tab_group),
        renderTextContentInMiuix = true,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MiuixTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(R.string.browser_tab_group_name_label),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tab_group_name"),
                    singleLine = true,
                )
                TabGroupColorSelector(selectedColor = color, onColorSelected = { color = it })
            }
        },
        confirmButton = {
            TeakTextButton(
                enabled = name.isNotBlank(),
                onClick = { onSave(name, color) },
                miuixText = stringResource(R.string.browser_save_tab_group),
                primary = true,
                content = {},
            )
        },
        dismissButton = {
            TeakTextButton(
                onClick = onDismiss,
                miuixText = stringResource(R.string.browser_cancel_selection),
                content = {},
            )
        },
    )
}

@Composable
private fun TabGroupColorSelector(
    selectedColor: TabGroupColor,
    onColorSelected: (TabGroupColor) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(R.string.browser_tab_group_color),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = colors.onSurfaceVariantSummary,
        )
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            TabGroupColor.entries.forEach { color ->
                Box(
                    modifier = Modifier
                        .testTag("tab_group_color:${color.name}")
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(color.toComposeColor(), CircleShape)
                        .then(
                            if (selectedColor == color) {
                                Modifier.border(3.dp, colors.onSurface, CircleShape)
                            } else {
                                Modifier
                            },
                        )
                        .clickable { onColorSelected(color) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (selectedColor == color) {
                        Icon(
                            painter = painterResource(R.drawable.icons_check),
                            contentDescription = stringResource(R.string.browser_tab_group_color_selected),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabsSelectionGlassMenu(
    groups: List<SmartTabGroup>,
    selectedCount: Int,
    onSelectAll: () -> Unit,
    onDeselectAll: () -> Unit,
    onMoveToGroup: (SmartTabGroup) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    var show by remember { mutableStateOf(false) }
    var choosingGroup by remember { mutableStateOf(false) }
    var anchor by remember { mutableStateOf(Rect.Zero) }

    Box(modifier = Modifier.onGloballyPositioned { anchor = it.boundsInWindow() }) {
        TeakTopGlassButton(
            onClick = {
                show = true
                choosingGroup = false
            },
            modifier = Modifier.testTag("tabs_selection_menu"),
        ) {
            Icon(
                painterResource(R.drawable.icons_more_vertical),
                stringResource(R.string.menu_more_options),
                tint = colors.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }

    TeakAnchoredGlassMenu(
        visible = show,
        onDismiss = { show = false },
        anchorInWindow = anchor,
        minWidth = 196.dp,
    ) {
        if (choosingGroup) {
            groups.forEach { group ->
                TabsGlassMenuItem(
                    label = group.name,
                    modifier = Modifier.testTag("tabs_move_to_group:${group.id}"),
                    onClick = {
                        show = false
                        onMoveToGroup(group)
                    },
                )
            }
        } else {
            if (groups.isNotEmpty()) {
                TabsGlassMenuItem(
                    label = stringResource(R.string.tabs_move_to_group),
                    enabled = selectedCount > 0,
                    onClick = { choosingGroup = true },
                )
            }
            TabsGlassMenuItem(
                label = stringResource(R.string.tabs_select_all),
                onClick = {
                    show = false
                    onSelectAll()
                },
            )
            TabsGlassMenuItem(
                label = stringResource(R.string.tabs_deselect_all),
                enabled = selectedCount > 0,
                onClick = {
                    show = false
                    onDeselectAll()
                },
            )
        }
    }
}

@Composable
private fun TabsGlassMenuItem(
    label: String,
    icon: Int? = null,
    enabled: Boolean = true,
    destructive: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val fg = when {
        !enabled -> colors.disabledOnSurface
        destructive -> MaterialTheme.colorScheme.error
        else -> colors.onSurface
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(text = label, color = fg, fontSize = 15.sp, modifier = Modifier.weight(1f))
    }
}

@Composable
fun AnimatedTabList(
    smartTabs: SmartTabsState,
    page: TabsPage,
    searchActive: Boolean,
    searchQuery: String,
    onClose: () -> Unit,
    onReplacementTabOpened: (String?) -> Unit = {},
    appViewModel: MidoriApplicationViewModel,
    tabsViewModel: TabsScreenViewModel,
    selectedTabId: String?,
    tabsViewOption: TabsViewOption,
    selectionMode: Boolean,
    selectedTabIds: Set<String>,
    selectionTargetGroupId: String?,
    onTabSelectionChange: (String) -> Unit,
    onEditGroup: (SmartTabGroup) -> Unit,
    onAddTabsToGroup: (SmartTabGroup) -> Unit,
    onDeleteGroup: (SmartTabGroup) -> Unit,
    onOpenGroup: (SmartTabGroup) -> Unit,
    onTabsDropped: (Set<String>, TabDropTarget) -> Unit,
    expandedGroupId: String?,
    onCollapseGroup: () -> Unit,
    onNewTabInGroup: (SmartTabGroup) -> Unit,
    onUngroup: (SmartTabGroup) -> Unit,
    onSelectGroup: (SmartTabGroup) -> Unit,
    onDragMoving: () -> Unit,
    onStartSelection: () -> Unit,
    onRemoveTabFromGroup: (String, String) -> Unit,
    onTabLongPressed: (TabSessionState) -> Unit,
    pageHeader: (@Composable () -> Unit)? = null,
    pageState: TeakPageScrollState? = null,
) {
    val normalTabs = remember(smartTabs) { smartTabs.forPageAndQuery(TabsPage.NORMAL, "") }
    val privateTabs = remember(smartTabs) { smartTabs.forPageAndQuery(TabsPage.PRIVATE, "") }
    fun initialIndex(tabs: SmartTabsState, layout: TabsViewOption) =
        tabs.selectedItemIndex(selectedTabId, layout).coerceAtLeast(0)
    val normalListState = rememberLazyListState(initialIndex(normalTabs, TabsViewOption.LIST))
    val privateListState = rememberLazyListState(initialIndex(privateTabs, TabsViewOption.LIST))
    val normalGridState = rememberLazyGridState(initialIndex(normalTabs, TabsViewOption.GRID))
    val privateGridState = rememberLazyGridState(initialIndex(privateTabs, TabsViewOption.GRID))
    val normalCarouselState = rememberLazyListState(initialIndex(normalTabs, TabsViewOption.CAROUSEL))
    val privateCarouselState = rememberLazyListState(initialIndex(privateTabs, TabsViewOption.CAROUSEL))
    val normalSearchCarouselState = rememberLazyListState()
    val privateSearchCarouselState = rememberLazyListState()
    val normalSearchListState = rememberLazyListState()
    val privateSearchListState = rememberLazyListState()
    val normalSearchGridState = rememberLazyGridState()
    val privateSearchGridState = rememberLazyGridState()
    var positionedViews by rememberSaveable(selectedTabId) { mutableStateOf(emptyList<String>()) }
    val tabClosedString = stringResource(id = R.string.browser_tab_closed)
    val onTabDeleted: (TabSessionState) -> Unit = { tab: SessionState ->
        val replacementTabId = tabsViewModel.removeTab(tab.id)
        appViewModel.showTabClosureSnackbar(tabClosedString)
        onReplacementTabOpened(replacementTabId)
    }

    key(page) {
        val targetPage = page
        val filteredTabs = remember(smartTabs, targetPage, searchQuery) {
            smartTabs.forPageAndQuery(targetPage, searchQuery)
        }
        val listState = when {
            searchActive && targetPage.isPrivate -> privateSearchListState
            searchActive -> normalSearchListState
            targetPage.isPrivate -> privateListState
            else -> normalListState
        }
        val gridState = when {
            searchActive && targetPage.isPrivate -> privateSearchGridState
            searchActive -> normalSearchGridState
            targetPage.isPrivate -> privateGridState
            else -> normalGridState
        }
        val carouselState = when {
            searchActive && targetPage.isPrivate -> privateSearchCarouselState
            searchActive -> normalSearchCarouselState
            targetPage.isPrivate -> privateCarouselState
            else -> normalCarouselState
        }
        TabsLayoutTransition(tabsViewOption) { layout ->
            val selectedIndex = remember(filteredTabs, selectedTabId, layout) {
                filteredTabs.selectedItemIndex(selectedTabId, layout)
            }
            val positionKey = "${page.name}/${layout.name}"

            LaunchedEffect(selectedTabId, layout, searchActive, selectionMode) {
                val interactionSource = when (layout) {
                    TabsViewOption.LIST -> listState.interactionSource
                    TabsViewOption.CAROUSEL -> carouselState.interactionSource
                    else -> gridState.interactionSource
                }
                interactionSource.interactions.collect { interaction ->
                    if (!searchActive && interaction is DragInteraction.Start && positionKey !in positionedViews) {
                        positionedViews = positionedViews + positionKey
                    }
                }
            }
            SideEffect {
                if (!searchActive && !selectionMode && positionKey !in positionedViews && selectedIndex >= 0) {
                    val headerOffset = if (pageHeader != null && layout != TabsViewOption.CAROUSEL) 1 else 0
                    when (layout) {
                        TabsViewOption.LIST -> listState.requestScrollToItem(selectedIndex + headerOffset)
                        TabsViewOption.CAROUSEL -> carouselState.requestScrollToItem(selectedIndex)
                        else -> gridState.requestScrollToItem(selectedIndex + headerOffset)
                    }
                    positionedViews = positionedViews + positionKey
                }
            }
            val onTabSelected = { tab: SessionState ->
                if (selectionMode) {
                    onTabSelectionChange(tab.id)
                } else {
                    tabsViewModel.selectTab(tab.id)
                    onClose()
                }
            }

            if (searchQuery.isNotBlank() && filteredTabs.isEmpty) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(
                            start = 16.dp,
                            end = 16.dp,
                            top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() +
                                TeakChromeDefaults.ContentTopPadding,
                        ),
                ) {
                    pageHeader?.invoke()
                    Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        EmptyPagePlaceholder(
                            icon = R.drawable.icons_search,
                            title = stringResource(R.string.browser_tabs_search_empty_title),
                            subtitle = stringResource(R.string.browser_tabs_search_empty_subtitle, searchQuery),
                        )
                    }
                }
            } else {
                SmartTabView(
                    state = filteredTabs,
                    private = targetPage.isPrivate,
                    selectedTabId = selectedTabId,
                    thumbnailStorage = tabsViewModel.thumbnailStorage,
                    browserIcons = tabsViewModel.browserIcons,
                    listState = listState,
                    gridState = gridState,
                    carouselState = carouselState,
                    modifier = Modifier.fillMaxSize(),
                    onTabSelected = onTabSelected,
                    onTabDeleted = onTabDeleted,
                    tabsViewOption = layout,
                    selectionMode = selectionMode,
                    selectedTabIds = selectedTabIds,
                    onTabSelectionChange = onTabSelectionChange,
                    onTabLongPressed = onTabLongPressed,
                    selectionTargetGroupId = selectionTargetGroupId,
                    onEditGroup = onEditGroup,
                    onAddTabsToGroup = onAddTabsToGroup,
                    onDeleteGroup = onDeleteGroup,
                    onOpenGroup = onOpenGroup,
                    onTabsDropped = onTabsDropped,
                    expandedGroupId = expandedGroupId,
                    onCollapseGroup = onCollapseGroup,
                    onNewTabInGroup = onNewTabInGroup,
                    onUngroup = onUngroup,
                    onSelectGroup = onSelectGroup,
                    onDragMoving = onDragMoving,
                    onStartSelection = onStartSelection,
                    onRemoveTabFromGroup = onRemoveTabFromGroup,
                    pageHeader = pageHeader,
                    pageState = pageState,
                )
            }
        }
    }
}

@Composable
internal fun TabsPageSelector(
    selectedPage: TabsPage,
    normalTabsCount: Int,
    privateTabsCount: Int,
    onPageSelected: (TabsPage) -> Unit,
    syncedTabsCount: Int = 0,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup()
            .clip(Capsule())
            .background(colors.surfaceContainer)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        TabsPage.entries.forEach { page ->
            val isSelected = selectedPage == page
            val contentColor = if (isSelected) colors.primary else colors.onSurfaceVariantSummary
            val label = when (page) {
                TabsPage.NORMAL -> stringResource(R.string.hyperfox_b_tabs_segment_normal)
                TabsPage.PRIVATE -> stringResource(R.string.hyperfox_b_tabs_segment_private)
                TabsPage.SYNCED -> stringResource(R.string.hyperfox_b_tabs_segment_synced)
            }
            val count = when (page) {
                TabsPage.NORMAL -> normalTabsCount
                TabsPage.PRIVATE -> privateTabsCount
                TabsPage.SYNCED -> syncedTabsCount
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 38.dp)
                    .clip(Capsule())
                    .background(if (isSelected) colors.onBackground.copy(alpha = 0.08f) else Color.Transparent)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onPageSelected(page) })
                    .padding(horizontal = 8.dp, vertical = 8.dp)
                    .testTag("tabs_page_${page.name}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            ) {
                if (page.isPrivate) {
                    Icon(
                        painterResource(R.drawable.icons_privacy_mask),
                        null,
                        Modifier.size(16.dp),
                        tint = contentColor,
                    )
                }
                Text(
                    text = label,
                    fontSize = 13.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(
                    text = count.toString(),
                    fontSize = 12.sp,
                    color = contentColor,
                )
            }
        }
    }
}
