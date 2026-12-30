package org.midorinext.android.ui.browser.home

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import com.aritxonly.teak.common.modal.MiuixBottomSheet
import com.aritxonly.teak.common.modal.SheetHeight
import com.kyant.shapes.Capsule
import java.io.File
import java.io.IOException
import kotlinx.coroutines.launch
import org.midorinext.android.R
import org.midorinext.android.newtab.CustomHomeWallpaper
import org.midorinext.android.newtab.HomeWallpaper
import org.midorinext.android.newtab.HomeWallpaperCategory
import org.midorinext.android.newtab.HomeWallpaperSelection
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val FILTER_ALL = "all"
private const val FILTER_CUSTOM = "custom"

@Composable
internal fun HomeWallpaperImage(
    wallpaper: HomeWallpaper,
    modifier: Modifier = Modifier,
    onReady: (Boolean) -> Unit = {},
    thumbnail: Boolean = false,
) {
    val image = if (thumbnail) wallpaper.thumbnail else wallpaper.image
    if (image == null) {
        Box(modifier.background(wallpaper.color?.let { Color(it) } ?: MiuixTheme.colorScheme.surface))
    } else {
        val context = LocalContext.current
        val request = remember(context, image) {
            ImageRequest.Builder(context).data(image).crossfade(false).build()
        }
        AsyncImage(
            model = request,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
            onSuccess = { onReady(true) },
            onError = { onReady(false) },
        )
    }
}

@Composable
internal fun HomeWallpaperImage(
    wallpaperId: String,
    customFile: File?,
    modifier: Modifier = Modifier,
    onReady: (Boolean) -> Unit = {},
    thumbnail: Boolean = false,
) {
    if (HomeWallpaperSelection.isCustomId(wallpaperId) && customFile != null && customFile.isFile) {
        val context = LocalContext.current
        val request = remember(context, customFile, customFile.lastModified()) {
            ImageRequest.Builder(context)
                .data(customFile)
                .crossfade(false)
                .build()
        }
        AsyncImage(
            model = request,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
            onSuccess = { onReady(true) },
            onError = { onReady(false) },
        )
    } else {
        HomeWallpaperImage(
            wallpaper = HomeWallpaper.fromId(wallpaperId),
            modifier = modifier,
            onReady = onReady,
            thumbnail = thumbnail,
        )
    }
}

@Composable
fun HomeWallpaperPicker(
    current: HomeWallpaper,
    onDismiss: () -> Unit,
    onApply: suspend (HomeWallpaper) -> Unit,
    selectedId: String = current.id,
    customWallpapers: List<CustomHomeWallpaper> = emptyList(),
    onImportCustom: (suspend (Uri) -> CustomHomeWallpaper)? = null,
    onDeleteCustom: (suspend (String) -> Unit)? = null,
    onApplyId: (suspend (String) -> Unit)? = null,
) {
    var previewId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeFilter by rememberSaveable { mutableStateOf(FILTER_ALL) }
    var saving by remember { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    var saveFailed by remember { mutableStateOf(false) }
    var importFailed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val supportsCustom = onImportCustom != null || customWallpapers.isNotEmpty()

    val previewCustom = remember(previewId, customWallpapers) {
        previewId?.let { id -> customWallpapers.firstOrNull { it.id == id } }
    }
    val previewBuiltIn = remember(previewId, previewCustom) {
        val id = previewId ?: return@remember null
        if (previewCustom != null || HomeWallpaperSelection.isCustomId(id)) null else HomeWallpaper.fromId(id)
    }
    val isPreviewing = previewCustom != null || previewBuiltIn != null
    var previewReady by remember(previewId) {
        mutableStateOf(previewCustom == null && previewBuiltIn?.image == null)
    }
    var previewFailed by remember(previewId) { mutableStateOf(false) }

    val close = { if (!saving && !importing) onDismiss() }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null || onImportCustom == null) return@rememberLauncherForActivityResult
        scope.launch {
            importing = true
            importFailed = false
            saveFailed = false
            try {
                val imported = onImportCustom(uri)
                previewId = imported.id
            } catch (_: IOException) {
                importFailed = true
            } catch (_: RuntimeException) {
                importFailed = true
            } finally {
                importing = false
            }
        }
    }

    val selectedCategory = remember(activeFilter) {
        HomeWallpaperCategory.entries.firstOrNull { it.name.lowercase() == activeFilter }
    }
    val showCustomSection = supportsCustom && (activeFilter == FILTER_ALL || activeFilter == FILTER_CUSTOM)
    val visibleBuiltIn = remember(activeFilter, selectedCategory) {
        when (activeFilter) {
            FILTER_CUSTOM -> emptyList()
            FILTER_ALL -> HomeWallpaper.entries
            else -> HomeWallpaper.entries.filter { it.category == selectedCategory }
        }
    }
    val initialGridIndex = remember(activeFilter, visibleBuiltIn, customWallpapers, selectedId, onImportCustom) {
        val addOffset = if (showCustomSection && onImportCustom != null) 1 else 0
        if (showCustomSection) {
            val customIndex = customWallpapers.indexOfFirst { it.id == selectedId }
            if (customIndex >= 0) return@remember addOffset + customIndex
        }
        val builtInIndex = visibleBuiltIn.indexOfFirst { it.id == selectedId }
        if (builtInIndex >= 0) {
            val customOffset = if (showCustomSection) addOffset + customWallpapers.size else 0
            customOffset + builtInIndex
        } else {
            0
        }
    }
    val galleryState = key(activeFilter) {
        rememberLazyGridState(initialFirstVisibleItemIndex = initialGridIndex.coerceAtLeast(0))
    }
    val colors = MiuixTheme.colorScheme

    val sheetTitle = when {
        previewCustom != null -> stringResource(R.string.home_wallpaper_custom_name)
        previewBuiltIn != null -> stringResource(previewBuiltIn.title)
        else -> stringResource(R.string.home_wallpaper_title)
    }

    MiuixBottomSheet(
        show = true,
        title = sheetTitle,
        startAction = if (isPreviewing) {
            {
                IconButton(
                    onClick = {
                        previewId = null
                        saveFailed = false
                    },
                    enabled = !saving,
                    modifier = Modifier.testTag("home_wallpaper_back"),
                ) {
                    Icon(
                        painterResource(R.drawable.icons_arrow_backward),
                        stringResource(R.string.home_wallpaper_back),
                        tint = colors.onSurface,
                    )
                }
            }
        } else null,
        endAction = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (previewCustom != null && onDeleteCustom != null) {
                    IconButton(
                        onClick = {
                            scope.launch {
                                saving = true
                                try {
                                    onDeleteCustom(previewCustom.id)
                                    previewId = null
                                } finally {
                                    saving = false
                                }
                            }
                        },
                        enabled = !saving,
                        modifier = Modifier.testTag("home_wallpaper_delete_custom"),
                    ) {
                        Icon(
                            painterResource(R.drawable.icons_trash),
                            stringResource(R.string.home_wallpaper_delete_custom),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                IconButton(onClick = close, enabled = !saving && !importing) {
                    Icon(
                        painterResource(R.drawable.icons_close),
                        stringResource(R.string.cancel),
                        tint = colors.onSurface,
                    )
                }
            }
        },
        onDismissRequest = close,
        sheetHeight = SheetHeight.FULL,
        contentFadeHeight = 8.dp,
        modifier = Modifier.testTag("home_wallpaper_picker"),
    ) { padding ->
        BackHandler(enabled = isPreviewing && !saving) { previewId = null }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = padding.calculateTopPadding())
                .padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(if (!isPreviewing) R.string.home_wallpaper_description else R.string.home_wallpaper_preview),
                fontSize = 13.5.sp,
                color = colors.onSurfaceVariantSummary,
            )

            if (!isPreviewing) {
                if (importFailed) {
                    Text(
                        text = stringResource(R.string.home_wallpaper_import_error),
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.sp,
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WallpaperFilterChip(
                        label = stringResource(R.string.home_wallpaper_all),
                        selected = activeFilter == FILTER_ALL,
                        modifier = Modifier.testTag("home_wallpaper_filter:all"),
                        onClick = { activeFilter = FILTER_ALL },
                    )
                    if (supportsCustom) {
                        WallpaperFilterChip(
                            label = stringResource(R.string.home_wallpaper_custom),
                            selected = activeFilter == FILTER_CUSTOM,
                            modifier = Modifier.testTag("home_wallpaper_filter:custom"),
                            onClick = { activeFilter = FILTER_CUSTOM },
                        )
                    }
                    HomeWallpaperCategory.entries.forEach { option ->
                        val filterKey = option.name.lowercase()
                        WallpaperFilterChip(
                            label = stringResource(option.title),
                            selected = activeFilter == filterKey,
                            modifier = Modifier.testTag("home_wallpaper_filter:$filterKey"),
                            onClick = { activeFilter = filterKey },
                        )
                    }
                }
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(96.dp),
                    state = galleryState,
                    modifier = Modifier
                        .weight(1f)
                        .nestedScroll(WallpaperGalleryScrollConnection)
                        .testTag("home_wallpaper_gallery"),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(bottom = padding.calculateBottomPadding() + 24.dp),
                ) {
                    if (showCustomSection && onImportCustom != null) {
                        item(key = "__add_custom__") {
                            AddCustomWallpaperTile(
                                busy = importing,
                                onClick = {
                                    importFailed = false
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                            )
                        }
                    }
                    if (showCustomSection) {
                        items(customWallpapers, key = { it.id }) { custom ->
                            CustomWallpaperTile(
                                custom = custom,
                                isSelected = custom.id == selectedId,
                                onClick = { previewId = custom.id },
                            )
                        }
                    }
                    items(visibleBuiltIn, key = { it.id }) { wallpaper ->
                        WallpaperTile(wallpaper, wallpaper.id == selectedId) { previewId = wallpaper.id }
                    }
                }
            } else {
                val activePreviewId = previewCustom?.id ?: previewBuiltIn!!.id
                Box(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(TeakContinuousCornerShape(22.dp))
                        .background(colors.surfaceContainer)
                        .testTag(
                            if (previewReady && !previewFailed) "home_wallpaper_preview:$activePreviewId"
                            else "home_wallpaper_loading_preview:$activePreviewId",
                        ),
                ) {
                    if (previewCustom != null) {
                        HomeWallpaperImage(
                            wallpaperId = previewCustom.id,
                            customFile = previewCustom.file,
                            modifier = Modifier.fillMaxSize(),
                            onReady = {
                                previewReady = true
                                previewFailed = !it
                            },
                        )
                    } else if (previewBuiltIn != null) {
                        HomeWallpaperImage(
                            previewBuiltIn,
                            Modifier.fillMaxSize(),
                            onReady = {
                                previewReady = true
                                previewFailed = !it
                            },
                        )
                    }
                    if (!previewReady) {
                        CircularProgressIndicator(Modifier.align(Alignment.Center))
                    }
                    if (previewFailed) {
                        Text(
                            stringResource(R.string.home_wallpaper_load_error),
                            Modifier
                                .align(Alignment.Center)
                                .padding(24.dp),
                            color = colors.onSurface,
                        )
                    }
                    if (previewBuiltIn == HomeWallpaper.NONE) {
                        Icon(
                            painterResource(R.drawable.icons_wallpaper),
                            null,
                            Modifier
                                .size(48.dp)
                                .align(Alignment.Center),
                            tint = colors.onSurfaceVariantSummary,
                        )
                    }
                }
                previewBuiltIn?.sourceUrl?.let { source ->
                    TextButton(
                        onClick = { uriHandler.openUri(source) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_wallpaper_credit"),
                    ) {
                        Text(
                            "${previewBuiltIn.photographer} · Unsplash",
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = colors.onSurfaceVariantSummary,
                        )
                    }
                }
                if (saveFailed) {
                    Text(
                        stringResource(R.string.home_wallpaper_save_error),
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 13.5.sp,
                    )
                }
                MiuixButton(
                    onClick = {
                        scope.launch {
                            saving = true
                            saveFailed = false
                            try {
                                if (previewCustom != null && onApplyId != null) {
                                    onApplyId(previewCustom.id)
                                } else if (previewBuiltIn != null) {
                                    if (onApplyId != null) onApplyId(previewBuiltIn.id) else onApply(previewBuiltIn)
                                }
                                onDismiss()
                            } catch (_: IOException) {
                                saveFailed = true
                            } finally {
                                saving = false
                            }
                        }
                    },
                    enabled = !saving && previewReady && !previewFailed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = padding.calculateBottomPadding() + 12.dp)
                        .heightIn(min = 50.dp)
                        .testTag("home_wallpaper_apply"),
                    colors = MiuixButtonDefaults.buttonColorsPrimary(
                        color = colors.primary,
                        disabledColor = colors.primary.copy(alpha = 0.42f),
                        contentColor = colors.onPrimary,
                        disabledContentColor = colors.onPrimary.copy(alpha = 0.7f),
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.home_wallpaper_apply),
                        color = colors.onPrimary,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }
    }
}

@Composable
private fun WallpaperFilterChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = modifier
            .clip(Capsule())
            .background(if (selected) colors.primary else colors.surfaceContainer)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) colors.onPrimary else colors.onSurface,
        )
    }
}

private object WallpaperGalleryScrollConnection : NestedScrollConnection {
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset =
        Offset(0f, available.y)

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity =
        Velocity(0f, available.y)
}

@Composable
private fun AddCustomWallpaperTile(
    busy: Boolean,
    onClick: () -> Unit,
) {
    val label = stringResource(R.string.home_wallpaper_add_custom)
    val colors = MiuixTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            onClick = onClick,
            enabled = !busy,
            shape = TeakContinuousCornerShape(22.dp),
            color = colors.primary.copy(alpha = 0.10f),
            border = BorderStroke(1.2.dp, colors.primary.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.7f)
                .testTag("home_wallpaper_add_custom")
                .semantics { contentDescription = label },
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(26.dp),
                        strokeWidth = 2.5.dp,
                        color = colors.primary,
                    )
                } else {
                    Icon(
                        painterResource(R.drawable.icons_add_tab),
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                        tint = colors.primary,
                    )
                }
            }
        }
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = colors.primary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CustomWallpaperTile(
    custom: CustomHomeWallpaper,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val title = stringResource(R.string.home_wallpaper_custom_name)
    val colors = MiuixTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            onClick = onClick,
            shape = TeakContinuousCornerShape(22.dp),
            border = BorderStroke(
                if (isSelected) 2.5.dp else 0.8.dp,
                if (isSelected) colors.primary else colors.dividerLine,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.7f)
                .testTag("home_wallpaper_option:${custom.id}")
                .semantics {
                    selected = isSelected
                    contentDescription = title
                },
        ) {
            Box {
                HomeWallpaperImage(
                    wallpaperId = custom.id,
                    customFile = custom.file,
                    modifier = Modifier.fillMaxSize(),
                    thumbnail = true,
                )
                if (isSelected) {
                    Surface(
                        color = colors.primary,
                        contentColor = colors.onPrimary,
                        shape = Capsule(),
                        modifier = Modifier
                            .padding(8.dp)
                            .align(Alignment.BottomEnd),
                    ) {
                        Icon(
                            painterResource(R.drawable.icons_check),
                            stringResource(R.string.home_wallpaper_selected),
                            Modifier
                                .padding(4.dp)
                                .size(16.dp),
                        )
                    }
                }
            }
        }
        Text(
            text = title,
            fontSize = 12.sp,
            color = colors.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WallpaperTile(wallpaper: HomeWallpaper, isSelected: Boolean, onClick: () -> Unit) {
    val title = stringResource(wallpaper.title)
    val colors = MiuixTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            onClick = onClick,
            shape = TeakContinuousCornerShape(22.dp),
            border = BorderStroke(
                if (isSelected) 2.5.dp else 0.8.dp,
                if (isSelected) colors.primary else colors.dividerLine,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.7f)
                .testTag("home_wallpaper_option:${wallpaper.id}")
                .semantics {
                    selected = isSelected
                    contentDescription = title
                },
        ) {
            Box {
                HomeWallpaperImage(wallpaper, Modifier.fillMaxSize(), thumbnail = true)
                if (wallpaper == HomeWallpaper.NONE) {
                    Icon(
                        painterResource(R.drawable.icons_wallpaper),
                        null,
                        Modifier
                            .size(30.dp)
                            .align(Alignment.Center),
                        tint = colors.onSurfaceVariantSummary,
                    )
                }
                if (isSelected) {
                    Surface(
                        color = colors.primary,
                        contentColor = colors.onPrimary,
                        shape = Capsule(),
                        modifier = Modifier
                            .padding(8.dp)
                            .align(Alignment.BottomEnd),
                    ) {
                        Icon(
                            painterResource(R.drawable.icons_check),
                            stringResource(R.string.home_wallpaper_selected),
                            Modifier
                                .padding(4.dp)
                                .size(16.dp),
                        )
                    }
                }
            }
        }
        Text(
            text = title,
            fontSize = 12.sp,
            color = colors.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
