package org.midorinext.android.ui.browser.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import com.aritxonly.teak.common.modal.AlertDialog as TeakAlertDialog
import com.aritxonly.teak.common.modal.MiuixBottomSheet
import com.aritxonly.teak.common.modal.SheetHeight
import com.aritxonly.teak.common.modal.TextButton as TeakTextButton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.midorinext.android.R
import org.midorinext.android.ext.toCleanHost
import org.midorinext.android.newtab.HomeSuggestedSite
import org.midorinext.android.newtab.homeSiteCategories
import org.midorinext.android.newtab.homeSuggestedSites
import org.midorinext.android.preferences.app.AppPreferences
import org.midorinext.android.preferences.app.HomeShortcut
import org.midorinext.android.ui.theme.HyperOnBackgroundVariantLight
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Stable
internal class HomeShortcutUiState {
    var collectionId by mutableStateOf<String?>(null)
    var pickerParentId by mutableStateOf<String?>(null)
    var selectedId by mutableStateOf<String?>(null)
    var editorId by mutableStateOf<String?>(null)
    var editorParentId by mutableStateOf("")
    var showEditor by mutableStateOf(false)
    var folderEditorId by mutableStateOf<String?>(null)
    var showFolderEditor by mutableStateOf(false)
    var movingId by mutableStateOf<String?>(null)
    var removingFolderId by mutableStateOf<String?>(null)
    var failed by mutableStateOf(false)
    var busy by mutableStateOf(false)

    companion object {
        val Saver = Saver<HomeShortcutUiState, Any>(
            save = { state ->
                arrayListOf(
                    "collection", state.collectionId, "picker", state.pickerParentId,
                    "selected", state.selectedId, "editor", state.editorId,
                    "editorParent", state.editorParentId, "showEditor", state.showEditor,
                    "folderEditor", state.folderEditorId, "showFolderEditor", state.showFolderEditor,
                    "moving", state.movingId, "removing", state.removingFolderId,
                )
            },
            restore = { saved ->
                if (saved !is List<*> || saved.size % 2 != 0) return@Saver null
                val fields = buildMap {
                    for (index in saved.indices step 2) {
                        val key = saved[index] as? String ?: return@Saver null
                        put(key, saved[index + 1])
                    }
                }
                HomeShortcutUiState().apply {
                    collectionId = fields["collection"] as? String
                    pickerParentId = fields["picker"] as? String
                    selectedId = fields["selected"] as? String
                    editorId = fields["editor"] as? String
                    editorParentId = fields["editorParent"] as? String ?: ""
                    showEditor = fields["showEditor"] as? Boolean ?: false
                    folderEditorId = fields["folderEditor"] as? String
                    showFolderEditor = fields["showFolderEditor"] as? Boolean ?: false
                    movingId = fields["moving"] as? String
                    removingFolderId = fields["removing"] as? String
                }
            },
        )
    }

    fun perform(scope: CoroutineScope, action: suspend () -> Boolean) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                failed = !action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed = true
            } finally {
                busy = false
            }
        }
    }
}

@Composable
internal fun rememberHomeShortcutUiState(): HomeShortcutUiState = key("native_home_shortcuts") {
    rememberSaveable(saver = HomeShortcutUiState.Saver) { HomeShortcutUiState() }
}

@Composable
internal fun HomeShortcutGrid(
    sites: List<HomeShortcut>,
    allSites: List<HomeShortcut>,
    preferences: AppPreferences,
    columns: Int,
    palette: HomePalette,
    wallpaper: Boolean,
    viewModel: NativeHomeViewModel,
    dataReady: Boolean,
    state: HomeShortcutUiState,
    onOpenUrl: (String) -> Unit,
) {
    val showAdd = !preferences.hideHomeAddShortcut
    val visible = sites.take(columns * 2 - if (showAdd) 1 else 0)
    val tiles: List<HomeShortcut?> = visible + if (showAdd) listOf(null) else emptyList()
    Column(Modifier.padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        tiles.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { site ->
                    key(site?.id ?: "add") {
                        HomeShortcutTile(
                            site = site,
                            allSites = allSites,
                            preferences = preferences,
                            palette = palette,
                            viewModel = viewModel,
                            dataReady = dataReady,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                when {
                                    site == null -> state.pickerParentId = ""
                                    site.isFolder -> state.collectionId = site.id
                                    else -> viewModel.openHomeShortcut(site, onOpenUrl)
                                }
                            },
                            onLongClick = site?.let { { state.selectedId = it.id } },
                        )
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeShortcutTile(
    site: HomeShortcut?,
    allSites: List<HomeShortcut>,
    preferences: AppPreferences,
    palette: HomePalette,
    viewModel: NativeHomeViewModel,
    dataReady: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
) {
    val size = if (preferences.homeLargeShortcuts) 62.dp else 48.dp
    val shape = homeShortcutIconShape(preferences.homeShortcutShape)
    val labelLines = if (LocalConfiguration.current.fontScale > 1.2f) 2 else 1
    val interactions = remember { MutableInteractionSource() }
    Column(
        modifier
            .homePressFeedback(interactions)
            .clip(RoundedCornerShape(12.dp))
            .testTag(if (site == null) "home_add_shortcut" else "home_shortcut_tile")
            .combinedClickable(
                interactionSource = interactions,
                indication = ripple(),
                onClick = onClick,
                onLongClick = onLongClick,
                onLongClickLabel = site?.let {
                    stringResource(if (it.isFolder) R.string.home_edit_folder else R.string.home_edit_shortcut)
                },
                role = Role.Button,
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(size + 6.dp), contentAlignment = Alignment.BottomCenter) {
            Surface(
                Modifier
                    .size(size)
                    .shadow(
                        if (site == null) 0.dp else 2.dp,
                        shape,
                        ambientColor = palette.primary.copy(alpha = 0.08f),
                        spotColor = palette.primary.copy(alpha = 0.12f),
                    )
                    .testTag("home_shortcut_icon"),
                shape = shape,
                color = if (site == null) Color.Transparent else palette.tile,
                border = BorderStroke(0.5.dp, palette.divider),
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    when {
                        site == null -> Icon(
                            painterResource(mozilla.components.ui.icons.R.drawable.mozac_ic_plus_24),
                            null,
                            Modifier.size(22.dp),
                            tint = palette.secondary,
                        )
                        site.isFolder -> {
                            val children = allSites.filter { it.parentId == site.id }.take(4)
                            if (children.isEmpty()) {
                                Icon(
                                    painterResource(R.drawable.icons_folder_add),
                                    null,
                                    Modifier.size(24.dp),
                                    tint = if (palette.tile.luminance() > 0.5f) {
                                        HyperOnBackgroundVariantLight
                                    } else {
                                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    },
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    children.chunked(2).forEach { row ->
                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            row.forEach {
                                                HomeFavicon(
                                                    it.url,
                                                    viewModel,
                                                    dataReady,
                                                    Modifier.size(if (preferences.homeLargeShortcuts) 22.dp else 16.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        else -> HomeFavicon(
                            site.url,
                            viewModel,
                            dataReady,
                            Modifier.size(if (preferences.homeLargeShortcuts) 38.dp else 26.dp),
                        )
                    }
                }
            }
        }
        Text(
            text = site?.title ?: stringResource(R.string.home_add_shortcut),
            modifier = Modifier.fillMaxWidth(),
            minLines = labelLines,
            maxLines = labelLines,
            overflow = TextOverflow.Ellipsis,
            fontSize = 12.sp,
            color = palette.primary,
            textAlign = TextAlign.Center,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun HomeShortcutDialogs(
    state: HomeShortcutUiState,
    sites: List<HomeShortcut>,
    viewModel: NativeHomeViewModel,
    dataReady: Boolean,
    onOpenUrl: (String) -> Unit,
) {
    val repository = viewModel.preferencesRepository
    val scope = rememberCoroutineScope()
    val colors = MiuixTheme.colorScheme
    val moveLeftOffset = if (LocalLayoutDirection.current == LayoutDirection.Rtl) 1 else -1
    val folders = sites.filter { it.isFolder }
    val selected = sites.firstOrNull { it.id == state.selectedId }
    val collection = state.collectionId
    val folder = folders.firstOrNull { it.id == collection }
    val showCollection = collection != null && (collection.isEmpty() || folder != null)

    if (showCollection && collection != null) {
        MiuixBottomSheet(
            show = true,
            title = folder?.title ?: stringResource(R.string.home_shortcuts),
            endAction = if (folder != null) {
                {
                    IconButton(
                        onClick = { state.selectedId = folder.id },
                        modifier = Modifier.testTag("home_folder_actions"),
                    ) {
                        Icon(
                            painterResource(R.drawable.icons_more_vertical),
                            stringResource(R.string.home_edit_folder),
                            tint = colors.onSurface,
                        )
                    }
                }
            } else null,
            onDismissRequest = { state.collectionId = null },
            sheetHeight = SheetHeight.MEDIUM,
            contentFadeHeight = 8.dp,
            modifier = Modifier.testTag("home_shortcuts_sheet"),
        ) { padding ->
            val children = sites.filter { it.parentId == collection }
            val collectionState = key(collection) { rememberLazyListState() }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .testTag("home_collection_list"),
                    state = collectionState,
                    contentPadding = PaddingValues(
                        top = padding.calculateTopPadding() + 4.dp,
                        bottom = padding.calculateBottomPadding() + 8.dp,
                    ),
                ) {
                    if (children.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(HomeCardShape)
                                    .background(colors.surfaceContainer)
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.home_folder_empty),
                                    color = colors.onSurfaceVariantSummary,
                                    fontSize = 14.sp,
                                )
                            }
                        }
                    } else {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(HomeCardShape)
                                    .background(colors.surfaceContainer),
                            ) {
                                children.forEachIndexed { index, site ->
                                    if (index > 0) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(horizontal = 16.dp),
                                            thickness = 0.5.dp,
                                            color = colors.dividerLine,
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("home_collection_item:${site.id}")
                                            .combinedClickable(
                                                onClick = {
                                                    if (site.isFolder) {
                                                        state.collectionId = site.id
                                                    } else if (viewModel.openHomeShortcut(site, onOpenUrl)) {
                                                        state.collectionId = null
                                                    }
                                                },
                                                onLongClick = { state.selectedId = site.id },
                                            )
                                            .padding(start = 16.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(TeakContinuousCornerShape(10.dp))
                                                .background(colors.surfaceVariant),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            if (site.isFolder) {
                                                Icon(
                                                    painterResource(R.drawable.icons_folder_add),
                                                    null,
                                                    tint = colors.onSurfaceVariantSummary,
                                                    modifier = Modifier.size(20.dp),
                                                )
                                            } else {
                                                HomeFavicon(site.url, viewModel, dataReady, Modifier.size(22.dp))
                                            }
                                        }
                                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = site.title,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = colors.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = if (site.isFolder) {
                                                    stringResource(
                                                        R.string.home_folder_contents,
                                                        sites.count { it.parentId == site.id },
                                                    )
                                                } else {
                                                    site.url.toCleanHost()
                                                },
                                                fontSize = 12.5.sp,
                                                color = colors.onSurfaceVariantSummary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        IconButton(onClick = { state.selectedId = site.id }) {
                                            Icon(
                                                painterResource(R.drawable.icons_more_vertical),
                                                stringResource(
                                                    if (site.isFolder) R.string.home_edit_folder else R.string.home_edit_shortcut,
                                                ),
                                                tint = colors.onSurfaceVariantSummary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                MiuixButton(
                    onClick = {
                        state.collectionId = null
                        state.pickerParentId = collection
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    colors = MiuixButtonDefaults.buttonColorsPrimary(
                        color = colors.primary,
                        contentColor = colors.onPrimary,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.home_add_shortcut),
                        color = colors.onPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }

    if (selected != null) {
        val siblings = sites.filter { it.parentId == selected.parentId }
        val position = siblings.indexOf(selected)
        TeakAlertDialog(
            show = true,
            onDismissRequest = { state.selectedId = null },
            miuixTitle = selected.title,
            renderTextContentInMiuix = true,
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    HomeAction(if (selected.isFolder) R.string.home_edit_folder else R.string.home_edit_shortcut) {
                        if (selected.isFolder) {
                            state.folderEditorId = selected.id
                            state.showFolderEditor = true
                        } else {
                            state.editorId = selected.id
                            state.editorParentId = selected.parentId
                            state.showEditor = true
                        }
                        state.selectedId = null
                    }
                    if (!selected.isFolder) {
                        HomeAction(R.string.home_move_to_folder) {
                            state.movingId = selected.id
                            state.selectedId = null
                        }
                    }
                    HomeAction(R.string.home_move_left, position + moveLeftOffset in siblings.indices && !state.busy) {
                        state.perform(scope) {
                            repository.moveHomeShortcut(selected.id, moveLeftOffset)
                            state.selectedId = null
                            true
                        }
                    }
                    HomeAction(R.string.home_move_right, position - moveLeftOffset in siblings.indices && !state.busy) {
                        state.perform(scope) {
                            repository.moveHomeShortcut(selected.id, -moveLeftOffset)
                            state.selectedId = null
                            true
                        }
                    }
                    HomeAction(
                        label = if (selected.isFolder) R.string.home_remove_folder else R.string.adblock_remove,
                        enabled = !state.busy,
                        destructive = true,
                    ) {
                        if (selected.isFolder) {
                            state.removingFolderId = selected.id
                            state.selectedId = null
                        } else {
                            state.perform(scope) {
                                repository.deleteHomeShortcut(selected.id)
                                state.selectedId = null
                                true
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TeakTextButton(
                    onClick = { state.selectedId = null },
                    miuixText = stringResource(R.string.cancel),
                    content = {},
                )
            },
        )
    }

    state.removingFolderId?.let { id ->
        TeakAlertDialog(
            show = true,
            onDismissRequest = { state.removingFolderId = null },
            miuixTitle = stringResource(R.string.home_remove_folder),
            miuixSummary = stringResource(R.string.home_remove_folder_message),
            confirmButton = {
                TeakTextButton(
                    enabled = !state.busy,
                    destructive = true,
                    miuixText = stringResource(R.string.adblock_remove),
                    onClick = {
                        state.perform(scope) {
                            repository.deleteHomeShortcut(id)
                            if (state.collectionId == id) state.collectionId = null
                            state.removingFolderId = null
                            true
                        }
                    },
                    content = {},
                )
            },
            dismissButton = {
                TeakTextButton(
                    onClick = { state.removingFolderId = null },
                    miuixText = stringResource(R.string.cancel),
                    content = {},
                )
            },
        )
    }

    state.movingId?.let { id ->
        TeakAlertDialog(
            show = true,
            onDismissRequest = { state.movingId = null },
            miuixTitle = stringResource(R.string.home_move_to_folder),
            renderTextContentInMiuix = true,
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                    items(listOf<String?>(null) + folders.map { it.id }) { target ->
                        val title = folders.firstOrNull { it.id == target }?.title
                            ?: stringResource(R.string.home_folder_root)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = !state.busy) {
                                    state.perform(scope) {
                                        repository.moveHomeShortcutToFolder(id, target.orEmpty())
                                            .also { if (it) state.movingId = null }
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 12.dp)
                                .testTag("home_move_target:${target.orEmpty()}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text = title, fontSize = 15.sp, color = colors.onSurface)
                        }
                    }
                }
            },
            confirmButton = {
                TeakTextButton(
                    onClick = { state.movingId = null },
                    miuixText = stringResource(R.string.cancel),
                    content = {},
                )
            },
        )
    }

    if (state.showFolderEditor) {
        val editing = folders.firstOrNull { it.id == state.folderEditorId }
        var title by rememberSaveable(editing?.id) { mutableStateOf(editing?.title.orEmpty()) }
        var attempted by rememberSaveable(editing?.id) { mutableStateOf(false) }
        TeakAlertDialog(
            show = true,
            onDismissRequest = { state.showFolderEditor = false },
            miuixTitle = stringResource(if (editing == null) R.string.home_add_folder else R.string.home_edit_folder),
            renderTextContentInMiuix = true,
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiuixTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = stringResource(R.string.bookmarks_folder_title_placeholder),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_folder_name"),
                    )
                    if (attempted && title.isBlank()) {
                        Text(
                            text = stringResource(R.string.home_folder_name_required),
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 12.5.sp,
                        )
                    }
                }
            },
            confirmButton = {
                TeakTextButton(
                    enabled = !state.busy,
                    primary = true,
                    miuixText = stringResource(R.string.bookmark_save),
                    modifier = Modifier.testTag("home_folder_save"),
                    onClick = {
                        attempted = true
                        if (title.isNotBlank()) {
                            state.perform(scope) {
                                repository.saveHomeFolder(editing?.id, title)
                                    .also { if (it) state.showFolderEditor = false }
                            }
                        }
                    },
                    content = {},
                )
            },
            dismissButton = {
                TeakTextButton(
                    onClick = { state.showFolderEditor = false },
                    miuixText = stringResource(R.string.cancel),
                    content = {},
                )
            },
        )
    }

    if (state.showEditor) {
        HomeShortcutEditor(
            site = sites.firstOrNull { it.id == state.editorId },
            busy = state.busy,
            onDismiss = { state.showEditor = false },
        ) { title, url ->
            state.perform(scope) {
                repository.saveHomeShortcut(state.editorId, title, url, state.editorParentId)
                    .also { if (it) state.showEditor = false }
            }
        }
    }

    state.pickerParentId?.let { parentId ->
        HomeSitePicker(parentId, state, sites, viewModel, dataReady)
    }

    TeakAlertDialog(
        show = state.failed,
        onDismissRequest = { state.failed = false },
        miuixSummary = stringResource(R.string.home_shortcut_save_failed),
        confirmButton = {
            TeakTextButton(
                onClick = { state.failed = false },
                miuixText = stringResource(R.string.ok),
                primary = true,
                content = {},
            )
        },
    )
}

@Composable
private fun HomeAction(
    label: Int,
    enabled: Boolean = true,
    destructive: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val fg = when {
        !enabled -> colors.disabledOnSurface
        destructive -> MaterialTheme.colorScheme.error
        else -> colors.onSurface
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(label),
            fontSize = 15.sp,
            color = fg,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun HomeSitePicker(
    parentId: String,
    state: HomeShortcutUiState,
    sites: List<HomeShortcut>,
    viewModel: NativeHomeViewModel,
    dataReady: Boolean,
) {
    val scope = rememberCoroutineScope()
    val colors = MiuixTheme.colorScheme
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var categoryId by rememberSaveable { mutableStateOf<String?>(null) }
    val category = homeSiteCategories.firstOrNull { it.id == categoryId }
    val categoryTitle = category?.let { stringResource(it.title) }
    val catalogSites = category?.sites ?: homeSuggestedSites
    val recent by viewModel.recentVisits.collectAsStateWithLifecycle(initialValue = emptyList())
    val bookmarks by produceState(initialValue = emptyList<HomePage>(), viewModel) {
        try {
            value = viewModel.savedBookmarks()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
        }
    }
    val existingUrls = sites.filter { !it.isFolder && it.parentId == parentId }.map { it.url }.toSet()

    MiuixBottomSheet(
        show = true,
        title = categoryTitle ?: stringResource(R.string.home_add_shortcut),
        startAction = if (category != null) {
            {
                IconButton(onClick = { categoryId = null }) {
                    Icon(
                        painterResource(R.drawable.icons_arrow_backward),
                        stringResource(R.string.home_site_categories),
                        tint = colors.onSurface,
                        modifier = Modifier.graphicsLayer { scaleX = if (isRtl) -1f else 1f },
                    )
                }
            }
        } else null,
        onDismissRequest = { state.pickerParentId = null },
        sheetHeight = SheetHeight.FULL,
        contentFadeHeight = 8.dp,
        modifier = Modifier.testTag("home_site_picker"),
    ) { padding ->
        BoxWithConstraints(
            Modifier.fillMaxSize(),
        ) {
            val columns = ((maxWidth - 32.dp) / 80.dp).toInt().coerceIn(2, 6)
            val listState = key(parentId, categoryId) { rememberLazyListState() }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 12.dp,
                    bottom = padding.calculateBottomPadding() + 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    MiuixButton(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_add_website"),
                        onClick = {
                            state.editorId = null
                            state.editorParentId = parentId
                            state.pickerParentId = null
                            state.showEditor = true
                        },
                        colors = MiuixButtonDefaults.buttonColorsPrimary(
                            color = colors.primary,
                            contentColor = colors.onPrimary,
                        ),
                    ) {
                        Icon(painterResource(R.drawable.icons_add_tab), null, Modifier.size(18.dp), tint = colors.onPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.home_add_website),
                            color = colors.onPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
                if (category == null) {
                    item {
                        Text(
                            text = stringResource(R.string.home_site_categories),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(homeSiteCategories, key = { it.id }) { option ->
                                Surface(
                                    onClick = { categoryId = option.id },
                                    color = colors.surfaceContainer,
                                    shape = TeakContinuousCornerShape(18.dp),
                                    modifier = Modifier
                                        .width(114.dp)
                                        .testTag("home_category:${option.id}"),
                                ) {
                                    Column(
                                        Modifier
                                            .heightIn(min = 90.dp)
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            painterResource(R.drawable.icons_folder),
                                            null,
                                            Modifier.size(22.dp),
                                            tint = colors.primary,
                                        )
                                        Text(
                                            text = stringResource(option.title),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = colors.onSurface,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Text(
                            text = stringResource(R.string.home_suggested_sites),
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                } else if (parentId.isEmpty()) {
                    item {
                        MiuixButton(
                            enabled = !state.busy && catalogSites.isNotEmpty(),
                            onClick = {
                                state.perform(scope) {
                                    viewModel.preferencesRepository.addHomeShortcutFolder(
                                        categoryTitle!!,
                                        catalogSites.map { it.title to it.url },
                                    ).also { if (it) state.pickerParentId = null }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_add_category_folder"),
                            colors = MiuixButtonDefaults.buttonColors(
                                color = colors.surfaceContainer,
                                contentColor = colors.onSurface,
                            ),
                        ) {
                            Icon(painterResource(R.drawable.icons_folder_add), null, Modifier.size(18.dp), tint = colors.onSurface)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.home_create_category_folder),
                                color = colors.onSurface,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }
                homeSuggestedSiteGrid(
                    catalogSites,
                    columns,
                    "catalog",
                    existingUrls,
                    state.busy,
                    viewModel,
                    dataReady,
                ) { site ->
                    state.perform(scope) {
                        viewModel.preferencesRepository.saveHomeShortcut(null, site.title, site.url, parentId)
                    }
                }
                if (category == null) {
                    if (recent.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.home_recent_visits),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurfaceVariantSummary,
                            )
                        }
                        homeSuggestedSiteGrid(
                            recent.take(8).map { HomeSuggestedSite(it.title, it.url) },
                            columns,
                            "recent",
                            existingUrls,
                            state.busy,
                            viewModel,
                            dataReady,
                        ) { site ->
                            state.perform(scope) {
                                viewModel.preferencesRepository.saveHomeShortcut(null, site.title, site.url, parentId)
                            }
                        }
                    }
                    if (bookmarks.isNotEmpty()) {
                        item {
                            Text(
                                text = stringResource(R.string.home_saved_bookmarks),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurfaceVariantSummary,
                            )
                        }
                        homeSuggestedSiteGrid(
                            bookmarks.map { HomeSuggestedSite(it.title, it.url) },
                            columns,
                            "bookmark",
                            existingUrls,
                            state.busy,
                            viewModel,
                            dataReady,
                        ) { site ->
                            state.perform(scope) {
                                viewModel.preferencesRepository.saveHomeShortcut(null, site.title, site.url, parentId)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun LazyListScope.homeSuggestedSiteGrid(
    sites: List<HomeSuggestedSite>,
    columns: Int,
    keyPrefix: String,
    existingUrls: Set<String>,
    busy: Boolean,
    viewModel: NativeHomeViewModel,
    dataReady: Boolean,
    onAdd: (HomeSuggestedSite) -> Unit,
) {
    items(sites.chunked(columns), key = { "$keyPrefix:${it.first().url}" }) { row ->
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            row.forEach { site ->
                key(site.url) {
                    HomeSuggestedSiteTile(
                        site = site,
                        added = site.url in existingUrls,
                        busy = busy,
                        viewModel = viewModel,
                        dataReady = dataReady,
                        modifier = Modifier.weight(1f),
                        onAdd = { onAdd(site) },
                    )
                }
            }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun HomeSuggestedSiteTile(
    site: HomeSuggestedSite,
    added: Boolean,
    busy: Boolean,
    viewModel: NativeHomeViewModel,
    dataReady: Boolean,
    modifier: Modifier = Modifier,
    onAdd: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val action = stringResource(if (added) R.string.home_site_added else R.string.home_add_shortcut)
    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = !added && !busy, role = Role.Button, onClickLabel = action, onClick = onAdd)
            .testTag("home_suggested_site:${site.url}")
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(56.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(56.dp)) {
                Surface(
                    Modifier
                        .size(48.dp)
                        .align(Alignment.Center),
                    shape = TeakContinuousCornerShape(14.dp),
                    color = colors.surfaceContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        HomeFavicon(site.url, viewModel, dataReady, Modifier.size(30.dp))
                    }
                }
                Surface(
                    Modifier
                        .size(20.dp)
                        .align(Alignment.BottomEnd),
                    shape = CircleShape,
                    color = if (added) colors.primary else colors.surfaceVariant,
                    contentColor = if (added) colors.onPrimary else colors.onSurface,
                ) {
                    Icon(
                        painterResource(if (added) R.drawable.icons_check else R.drawable.icons_add_tab),
                        action,
                        Modifier.padding(3.dp),
                    )
                }
            }
        }
        Text(
            text = site.title,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 32.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            fontSize = 11.5.sp,
            color = colors.onSurface,
        )
    }
}
