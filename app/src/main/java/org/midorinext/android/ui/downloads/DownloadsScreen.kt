package org.midorinext.android.ui.downloads

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aritxonly.teak.common.modal.AlertDialog
import com.aritxonly.teak.common.modal.TextButton
import com.aritxonly.teak.common.settings.TeakSettingsCard
import com.aritxonly.teak.common.settings.TeakSettingsSwitchRow
import mozilla.components.browser.state.state.content.DownloadState
import org.midorinext.android.R
import org.midorinext.android.preferences.app.DownloadRemovalBehavior
import org.midorinext.android.ui.theme.HyperDanger
import org.midorinext.android.ui.theme.HyperSuccess
import org.midorinext.android.ui.theme.HyperWarning
import org.midorinext.android.ui.widgets.EmptyPagePlaceholder
import org.midorinext.android.ui.widgets.HyperCard
import org.midorinext.android.ui.widgets.HyperListPage
import org.midorinext.android.ui.widgets.HyperPrimaryButton
import org.midorinext.android.ui.widgets.HyperSecondaryButton
import org.midorinext.android.ui.widgets.HyperTagPill
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.max

@Composable
fun DownloadsScreen(
    onClose: () -> Unit,
    viewModel: DownloadsScreenViewModel = hiltViewModel(),
) {
    val activeDownloads by viewModel.downloads.collectAsStateWithLifecycle()
    val storedDownloads by viewModel.storedDownloads.collectAsStateWithLifecycle()
    val wifiOnly by viewModel.wifiOnly.collectAsStateWithLifecycle()
    val removalBehavior by viewModel.removalBehavior.collectAsStateWithLifecycle()
    var downloadPendingRemoval by remember { mutableStateOf<DownloadState?>(null) }

    val downloads = remember(activeDownloads, storedDownloads) {
        (activeDownloads + storedDownloads)
            .distinctBy { it.id }
            .sortedByDescending { it.createdTime }
    }

    BackHandler { onClose() }

    HyperListPage(
        title = stringResource(R.string.browser_downloads),
        subtitle = if (downloads.isEmpty()) {
            stringResource(R.string.hyperfox_downloads_subtitle_empty)
        } else {
            stringResource(R.string.hyperfox_downloads_subtitle_count, downloads.size)
        },
        onBack = onClose,
        verticalSpacing = 10.dp,
    ) {
        item(key = "downloads_wifi_only") {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                TeakSettingsCard {
                    TeakSettingsSwitchRow(
                        title = stringResource(R.string.download_wifi_only),
                        description = stringResource(R.string.download_wifi_only_summary),
                        checked = wifiOnly,
                        onCheckedChange = viewModel::updateWifiOnly,
                    )
                }
            }
        }

        if (downloads.isEmpty()) {
            item(key = "downloads_empty") {
                EmptyPagePlaceholder(
                    icon = R.drawable.icons_download,
                    title = stringResource(R.string.downloads_empty_title),
                    subtitle = stringResource(R.string.downloads_empty_summary),
                )
            }
        } else {
            items(downloads, key = { it.id }) { download ->
                DownloadCard(
                    download = download,
                    viewModel = viewModel,
                    removalBehavior = removalBehavior,
                    onAskToRemove = { downloadPendingRemoval = it },
                )
            }
        }
    }

    downloadPendingRemoval?.let { download ->
        AlertDialog(
            show = true,
            onDismissRequest = { downloadPendingRemoval = null },
            miuixTitle = stringResource(R.string.download_removal_confirm_title),
            renderTextContentInMiuix = true,
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = download.fileName ?: download.url,
                        fontSize = 14.sp,
                        color = MiuixTheme.colorScheme.onBackgroundVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    HyperSecondaryButton(
                        text = stringResource(R.string.download_removal_confirm_history),
                        onClick = {
                            viewModel.remove(download, removeFromDisk = false)
                            downloadPendingRemoval = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.remove(download, removeFromDisk = true)
                        downloadPendingRemoval = null
                    },
                    miuixText = stringResource(R.string.download_removal_confirm_delete),
                    destructive = true,
                ) {}
            },
            dismissButton = {
                TextButton(
                    onClick = { downloadPendingRemoval = null },
                    miuixText = stringResource(R.string.download_removal_cancel),
                ) {}
            },
        )
    }
}

@Composable
private fun DownloadCard(
    download: DownloadState,
    viewModel: DownloadsScreenViewModel,
    removalBehavior: DownloadRemovalBehavior,
    onAskToRemove: (DownloadState) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val progress = download.progress
    val statusText = downloadStatusText(download, viewModel)
    val badgeInfo = downloadBadge(download.status, colors.primary, colors.onBackgroundVariant)

    HyperCard {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = download.fileName ?: download.url,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                HyperTagPill(
                    text = stringResource(badgeInfo.first),
                    tint = badgeInfo.second,
                )
            }

            Text(
                text = statusText,
                fontSize = 13.sp,
                color = colors.onBackgroundVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            if (download.status == DownloadState.Status.DOWNLOADING) {
                LinearProgressIndicator(
                    progress = { (progress ?: 0f).coerceIn(0f, 1f) },
                    height = 5.dp,
                    colors = ProgressIndicatorDefaults.progressIndicatorColors(
                        foregroundColor = colors.primary,
                        backgroundColor = colors.surfaceVariant,
                    ),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (download.status) {
                    DownloadState.Status.DOWNLOADING -> {
                        HyperSecondaryButton(
                            text = stringResource(R.string.download_pause),
                            onClick = { viewModel.pause(download) },
                            modifier = Modifier.weight(1f),
                        )
                        HyperSecondaryButton(
                            text = stringResource(R.string.download_cancel),
                            tint = HyperDanger,
                            onClick = { viewModel.cancel(download) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    DownloadState.Status.PAUSED -> {
                        HyperPrimaryButton(
                            text = stringResource(R.string.download_resume),
                            onClick = { viewModel.resume(download) },
                            modifier = Modifier.weight(1f),
                        )
                        HyperSecondaryButton(
                            text = stringResource(R.string.download_cancel),
                            tint = HyperDanger,
                            onClick = { viewModel.cancel(download) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    DownloadState.Status.FAILED -> {
                        HyperPrimaryButton(
                            text = stringResource(R.string.retry_download),
                            onClick = { viewModel.retry(download) },
                            modifier = Modifier.weight(1f),
                        )
                        HyperSecondaryButton(
                            text = stringResource(R.string.download_remove),
                            tint = HyperDanger,
                            onClick = { removeDownload(download, removalBehavior, viewModel, onAskToRemove) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    DownloadState.Status.COMPLETED -> {
                        HyperPrimaryButton(
                            text = stringResource(R.string.download_open),
                            onClick = { viewModel.open(download) },
                            modifier = Modifier.weight(1f),
                        )
                        HyperSecondaryButton(
                            text = stringResource(R.string.download_remove),
                            tint = HyperDanger,
                            onClick = { removeDownload(download, removalBehavior, viewModel, onAskToRemove) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    DownloadState.Status.CANCELLED,
                    DownloadState.Status.INITIATED -> {
                        HyperSecondaryButton(
                            text = stringResource(R.string.download_remove),
                            tint = HyperDanger,
                            onClick = { removeDownload(download, removalBehavior, viewModel, onAskToRemove) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

private fun downloadBadge(
    status: DownloadState.Status,
    primaryColor: Color,
    mutedColor: Color,
): Pair<Int, Color> = when (status) {
    DownloadState.Status.DOWNLOADING -> R.string.download_status_downloading to primaryColor
    DownloadState.Status.PAUSED -> R.string.download_pause to HyperWarning
    DownloadState.Status.FAILED -> R.string.download_status_failed to HyperDanger
    DownloadState.Status.COMPLETED -> R.string.hyperfox_done to HyperSuccess
    DownloadState.Status.CANCELLED -> R.string.download_status_cancelled to mutedColor
    DownloadState.Status.INITIATED -> R.string.download_status_pending to mutedColor
}

private fun removeDownload(
    download: DownloadState,
    behavior: DownloadRemovalBehavior,
    viewModel: DownloadsScreenViewModel,
    onAskToRemove: (DownloadState) -> Unit,
) {
    when (behavior) {
        DownloadRemovalBehavior.DOWNLOAD_REMOVAL_DELETE_FROM_DEVICE -> {
            viewModel.remove(download, removeFromDisk = true)
        }
        DownloadRemovalBehavior.DOWNLOAD_REMOVAL_REMOVE_FROM_HISTORY -> {
            viewModel.remove(download, removeFromDisk = false)
        }
        DownloadRemovalBehavior.DOWNLOAD_REMOVAL_ASK,
        DownloadRemovalBehavior.UNRECOGNIZED -> onAskToRemove(download)
    }
}

@Composable
private fun downloadStatusText(
    download: DownloadState,
    viewModel: DownloadsScreenViewModel,
): String {
    val copied = viewModel.fileSizeFormatter.formatSizeInBytes(download.currentBytesCopied)
    val total = download.contentLength?.let { viewModel.fileSizeFormatter.formatSizeInBytes(it) }
    val progress = if (total != null) "$copied / $total" else copied

    return when (download.status) {
        DownloadState.Status.DOWNLOADING -> {
            val eta = estimateEta(download)
            listOfNotNull(
                stringResource(R.string.download_status_downloading),
                progress,
                eta?.let { stringResource(R.string.download_eta, it) },
            ).joinToString(" · ")
        }
        DownloadState.Status.PAUSED -> stringResource(R.string.download_status_paused, progress)
        DownloadState.Status.FAILED -> stringResource(R.string.download_status_failed)
        DownloadState.Status.COMPLETED -> stringResource(R.string.download_status_completed, progress)
        DownloadState.Status.CANCELLED -> stringResource(R.string.download_status_cancelled)
        DownloadState.Status.INITIATED -> stringResource(R.string.download_status_pending)
    }
}

private fun estimateEta(download: DownloadState): String? {
    val total = download.contentLength ?: return null
    val remaining = total - download.currentBytesCopied
    if (remaining <= 0L || download.currentBytesCopied <= 0L) return null

    val elapsedMs = max(1L, System.currentTimeMillis() - download.createdTime)
    val bytesPerSecond = download.currentBytesCopied * 1000L / elapsedMs
    if (bytesPerSecond <= 0L) return null

    val seconds = remaining / bytesPerSecond
    val minutes = seconds / 60
    val rest = seconds % 60
    return if (minutes > 0) "${minutes}m ${rest}s" else "${rest}s"
}
