package org.midorinext.android.pwa

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aritxonly.teak.common.chrome.TeakChromeDefaults
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import com.aritxonly.teak.common.chrome.TeakLargeTitle
import com.aritxonly.teak.common.chrome.TeakLoadingIndicator
import com.aritxonly.teak.common.chrome.TeakPageScaffold
import com.aritxonly.teak.common.chrome.TrackTeakPageScroll
import com.aritxonly.teak.common.chrome.rememberTeakPageScrollState
import com.aritxonly.teak.common.modal.AlertDialog
import com.aritxonly.teak.common.modal.TextButton
import com.aritxonly.teak.common.navigation.TeakPagerTabs
import org.midorinext.android.R
import org.midorinext.android.ui.theme.HyperDanger
import org.midorinext.android.ui.theme.HyperSuccess
import org.midorinext.android.ui.widgets.EmptyPagePlaceholder
import org.midorinext.android.ui.widgets.HyperCard
import org.midorinext.android.ui.widgets.HyperPrimaryButton
import org.midorinext.android.ui.widgets.HyperSecondaryButton
import org.midorinext.android.ui.widgets.HyperTagPill
import org.midorinext.android.ui.widgets.rememberHyperBackAction
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.net.URI

@Composable
fun WebAppsScreen(viewModel: WebAppsViewModel = hiltViewModel()) {
    val apps by viewModel.apps.collectAsStateWithLifecycle()
    val installingUrl by viewModel.installingUrl.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val colors = MiuixTheme.colorScheme
    val backAction = rememberHyperBackAction()
    val pageState = rememberTeakPageScrollState()
    val gridState = rememberLazyGridState()

    var tab by remember { mutableIntStateOf(0) }
    var suggestion by remember { mutableStateOf<WebAppSuggestion?>(null) }
    var removing by remember { mutableStateOf<InstalledWebApp?>(null) }
    var clearing by remember { mutableStateOf<InstalledWebApp?>(null) }
    val installFailed = stringResource(R.string.pwa_install_failed)
    val installedUrls = remember(apps) { apps.mapTo(hashSetOf()) { it.startUrl } }

    val tabOptions = listOf(
        stringResource(R.string.pwa_installed_tab),
        stringResource(R.string.pwa_discover_tab),
    )
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    TeakPageScaffold(
        title = stringResource(R.string.pwa_manage_title),
        onBack = backAction,
        pageState = pageState,
    ) {
        TrackTeakPageScroll(gridState, pageState)
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Adaptive(if (tab == 0) 164.dp else 112.dp),
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(
                start = TeakChromeDefaults.ContentHorizontalPadding,
                end = TeakChromeDefaults.ContentHorizontalPadding,
                top = statusTop + TeakChromeDefaults.ContentTopPadding,
                bottom = navBottom + TeakChromeDefaults.ContentBottomPadding,
            ),
        ) {
            item(key = "pwa_title", span = { GridItemSpan(maxLineSpan) }) {
                TeakLargeTitle(
                    title = stringResource(R.string.pwa_manage_title),
                    subtitle = stringResource(R.string.pwa_manage_summary),
                    pageState = pageState,
                )
            }

            item(key = "pwa_tabs", span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp, bottom = 4.dp),
                ) {
                    TeakPagerTabs(
                        options = tabOptions,
                        selected = tab,
                        onSelect = { tab = it },
                        itemWidth = 96.dp,
                        backdrop = null,
                        plain = true,
                    )
                }
            }

            if (tab == 0) {
                if (apps.isEmpty()) {
                    item(key = "pwa_empty", span = { GridItemSpan(maxLineSpan) }) {
                        EmptyPagePlaceholder(
                            icon = R.drawable.icons_grid,
                            title = stringResource(R.string.pwa_manage_title),
                            subtitle = stringResource(R.string.pwa_empty),
                        )
                    }
                } else {
                    items(apps, key = { "installed_${it.startUrl}" }) { app ->
                        InstalledCard(
                            app = app,
                            viewModel = viewModel,
                            onOpen = {
                                context.startActivity(
                                    Intent(context, WebAppActivity::class.java).apply {
                                        action = Intent.ACTION_VIEW
                                        data = Uri.parse(app.startUrl)
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_DOCUMENT)
                                    },
                                )
                            },
                            onRemove = { removing = app },
                            onClear = { clearing = app },
                        )
                    }
                }
            } else {
                items(WebAppCatalog.suggestions, key = { "discover_${it.url}" }) { item ->
                    HyperCard(
                        horizontalMargin = 0.dp,
                        insideMargin = PaddingValues(12.dp),
                        onClick = { suggestion = item },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            WebAppIcon(item.url, item.name, viewModel, Modifier.size(52.dp))
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = item.name,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (item.url in installedUrls) {
                                Spacer(Modifier.height(6.dp))
                                HyperTagPill(
                                    text = stringResource(R.string.pwa_installed_badge),
                                    tint = HyperSuccess,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    suggestion?.let { item ->
        val installed = apps.any { it.startUrl == item.url }
        AlertDialog(
            show = true,
            onDismissRequest = { if (installingUrl == null) suggestion = null },
            miuixTitle = item.name,
            renderTextContentInMiuix = true,
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    WebAppIcon(item.url, item.name, viewModel, Modifier.size(64.dp))
                    Text(
                        text = runCatching { URI(item.url).host }.getOrNull() ?: item.url,
                        fontSize = 13.sp,
                        color = colors.onBackgroundVariant,
                    )
                    Text(
                        text = stringResource(R.string.pwa_install_explanation),
                        fontSize = 14.sp,
                        color = colors.onSurfaceVariantSummary,
                        textAlign = TextAlign.Center,
                    )
                    if (installingUrl == item.url) {
                        TeakLoadingIndicator(size = 20.dp)
                    }
                }
            },
            confirmButton = {
                if (installed) {
                    TextButton(
                        onClick = {
                            tab = 0
                            suggestion = null
                        },
                        miuixText = stringResource(R.string.pwa_installed_tab),
                        primary = true,
                    ) {}
                } else {
                    TextButton(
                        enabled = installingUrl == null,
                        onClick = {
                            viewModel.install(item) { success ->
                                if (success) tab = 0
                                else Toast.makeText(context, installFailed, Toast.LENGTH_SHORT).show()
                                suggestion = null
                            }
                        },
                        miuixText = stringResource(R.string.pwa_install_action),
                        primary = true,
                    ) {}
                }
            },
            dismissButton = {
                TextButton(
                    enabled = installingUrl == null,
                    onClick = { suggestion = null },
                    miuixText = stringResource(R.string.pwa_cancel),
                ) {}
            },
        )
    }

    removing?.let { app ->
        AlertDialog(
            show = true,
            onDismissRequest = { removing = null },
            miuixTitle = stringResource(R.string.pwa_remove_title, app.name),
            miuixSummary = stringResource(R.string.pwa_remove_explanation),
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.uninstall(app)
                        removing = null
                    },
                    miuixText = stringResource(R.string.pwa_remove),
                    destructive = true,
                ) {}
            },
            dismissButton = {
                TextButton(
                    onClick = { removing = null },
                    miuixText = stringResource(R.string.pwa_cancel),
                ) {}
            },
        )
    }

    clearing?.let { app ->
        val failed = stringResource(R.string.pwa_clear_data_failed)
        val done = stringResource(R.string.pwa_clear_data_done)
        AlertDialog(
            show = true,
            onDismissRequest = { clearing = null },
            miuixTitle = stringResource(R.string.pwa_clear_data_title, app.name),
            miuixSummary = stringResource(R.string.pwa_clear_data_explanation),
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearSiteData(app) { success ->
                            Toast.makeText(context, if (success) done else failed, Toast.LENGTH_SHORT).show()
                        }
                        clearing = null
                    },
                    miuixText = stringResource(R.string.pwa_clear_data),
                    destructive = true,
                ) {}
            },
            dismissButton = {
                TextButton(
                    onClick = { clearing = null },
                    miuixText = stringResource(R.string.pwa_cancel),
                ) {}
            },
        )
    }
}

@Composable
private fun InstalledCard(
    app: InstalledWebApp,
    viewModel: WebAppsViewModel,
    onOpen: () -> Unit,
    onRemove: () -> Unit,
    onClear: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    HyperCard(
        horizontalMargin = 0.dp,
        insideMargin = PaddingValues(14.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                WebAppIcon(app.startUrl, app.name, viewModel, Modifier.size(42.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = runCatching { URI(app.startUrl).host }.getOrNull() ?: app.startUrl,
                        fontSize = 12.sp,
                        color = colors.onBackgroundVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.pwa_enabled),
                    fontSize = 13.sp,
                    color = colors.onSurfaceVariantSummary,
                )
                val description = stringResource(R.string.pwa_enable_app, app.name)
                Switch(
                    checked = app.enabled,
                    onCheckedChange = { viewModel.setEnabled(app, it) },
                    modifier = Modifier.semantics { contentDescription = description },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HyperPrimaryButton(
                    text = stringResource(R.string.pwa_open),
                    enabled = app.enabled,
                    onClick = onOpen,
                    modifier = Modifier.weight(1f),
                )
                HyperSecondaryButton(
                    text = stringResource(R.string.pwa_remove),
                    tint = HyperDanger,
                    onClick = onRemove,
                    modifier = Modifier.weight(1f),
                )
            }

            HyperSecondaryButton(
                text = stringResource(R.string.pwa_clear_data),
                onClick = onClear,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun WebAppIcon(
    url: String,
    name: String,
    viewModel: WebAppsViewModel,
    modifier: Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val bitmap by produceState<android.graphics.Bitmap?>(initialValue = null, url) {
        value = viewModel.loadIcon(url)
    }
    val shape = TeakContinuousCornerShape(14.dp)
    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = null,
            modifier = modifier.clip(shape),
        )
    } else {
        Box(
            modifier = modifier
                .clip(shape)
                .background(colors.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = name.take(1).uppercase(),
                color = colors.primary,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
