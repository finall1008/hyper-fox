package org.midorinext.android.ui.browser.toolbar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import com.aritxonly.teak.common.modal.MiuixBottomSheet
import com.aritxonly.teak.common.modal.SheetHeight
import org.midorinext.android.R
import org.midorinext.android.ui.widgets.UrlIcon
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SiteSecurityIcon(toolbarState: BrowserToolbarState) {
    val siteSecurity by toolbarState.siteSecurity.collectAsStateWithLifecycle()
    val colors = MiuixTheme.colorScheme

    siteSecurity?.let { securityInfo ->
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .clickable { toolbarState.updateShowSiteSecurity(true) },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(
                    id = if (securityInfo.isSecure) R.drawable.icons_lock else R.drawable.icons_lock_off,
                ),
                contentDescription = "security icon",
                tint = if (securityInfo.isSecure) LocalContentColor.current else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(16.dp),
            )
        }

        MiuixBottomSheet(
            show = toolbarState.showSiteSecurity,
            title = securityInfo.host.ifEmpty { toolbarState.text.text },
            onDismissRequest = { toolbarState.updateShowSiteSecurity(false) },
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(TeakContinuousCornerShape(22.dp))
                        .background(colors.surfaceContainer)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(TeakContinuousCornerShape(12.dp))
                            .background(
                                if (securityInfo.isSecure) colors.primary.copy(alpha = 0.12f)
                                else MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(
                                id = if (securityInfo.isSecure) R.drawable.icons_lock else R.drawable.icons_lock_off,
                            ),
                            tint = if (securityInfo.isSecure) colors.primary else MaterialTheme.colorScheme.error,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = stringResource(
                                id = if (securityInfo.isSecure) R.string.browser_site_secure else R.string.browser_site_insecure,
                            ),
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            UrlIcon(
                                browserIcons = toolbarState.browserIcons,
                                url = toolbarState.currentUrl.value ?: "",
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape),
                            )
                            Text(
                                text = securityInfo.host.ifEmpty { toolbarState.text.text },
                                fontSize = 13.sp,
                                color = colors.onSurfaceVariantSummary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    } ?: Box(modifier = Modifier.size(24.dp))
}
