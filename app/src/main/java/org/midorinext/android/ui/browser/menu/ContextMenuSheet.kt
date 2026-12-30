package org.midorinext.android.ui.browser.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import mozilla.components.concept.engine.HitResult
import mozilla.components.feature.contextmenu.ContextMenuCandidate
import org.midorinext.android.R
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ContextMenuSheet(
    hit: HitResult,
    candidates: List<ContextMenuCandidate>,
    onDismissRequest: () -> Unit,
    onCandidateSelected: (ContextMenuCandidate) -> Unit,
) {
    var selected by remember { mutableStateOf<ContextMenuCandidate?>(null) }
    BrowserMenuSheet(
        onDismissRequest = {
            selected?.let(onCandidateSelected) ?: onDismissRequest()
        },
        navigation = { ContextMenuHeader(hit) },
    ) { dismiss ->
        BrowserMenuGroup {
            candidates.forEach { candidate ->
                BrowserMenuRow(
                    text = candidate.label,
                    icon = contextMenuIcon(candidate.id),
                    enabled = selected == null,
                    modifier = Modifier.testTag("context_menu_${candidate.id.substringAfterLast('.')}"),
                    onClick = {
                        selected = candidate
                        dismiss()
                    },
                )
            }
        }
    }
}

@Composable
private fun ContextMenuHeader(hit: HitResult) {
    val colors = MiuixTheme.colorScheme
    val title = when (hit) {
        is HitResult.UNKNOWN -> hit.linkText
        is HitResult.IMAGE -> hit.title
        is HitResult.VIDEO -> hit.title
        is HitResult.AUDIO -> hit.title
        else -> null
    }?.takeIf { it.isNotBlank() }?.take(ContextMenuCandidate.MAX_TITLE_LENGTH)
    val url = when (hit) {
        is HitResult.IMAGE_SRC -> hit.uri
        else -> hit.src
    }.take(ContextMenuCandidate.MAX_TITLE_LENGTH)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("context_menu_sheet")
            .padding(start = 18.dp, end = 18.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(TeakContinuousCornerShape(12.dp))
                .background(colors.surfaceContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.icons_internet),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = colors.onSurfaceVariantSummary,
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            if (title != null) {
                Text(
                    text = title,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = url,
                fontSize = if (title == null) 15.sp else 12.5.sp,
                fontWeight = if (title == null) FontWeight.Medium else FontWeight.Normal,
                color = if (title == null) colors.onSurface else colors.onSurfaceVariantSummary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun contextMenuIcon(id: String): Int = when (id.substringAfterLast('.')) {
    "open_in_new_tab", "open_image_in_new_tab" -> R.drawable.icons_add_tab
    "open_in_private_tab" -> R.drawable.icons_privacy_mask
    "copy_link", "copy_link_text", "copy_image", "copy_image_location", "copy_email_address" -> R.drawable.icons_paste
    "download_link", "save_image", "save_video" -> R.drawable.icons_download
    "share_link", "share_image", "share_email" -> R.drawable.icons_share
    "add_to_contact" -> R.drawable.icons_account
    else -> R.drawable.icons_open
}
