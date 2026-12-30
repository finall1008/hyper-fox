package org.midorinext.android.ui.browser.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kyant.shapes.Capsule
import org.midorinext.android.R
import org.midorinext.android.ui.sync.LocalFirefoxSyncUiState
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun BrowserMenuSyncCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val syncState = LocalFirefoxSyncUiState.current
    val colors = MiuixTheme.colorScheme

    val title = if (syncState.signedIn) {
        syncState.displayName.ifBlank { syncState.email }.ifBlank {
            stringResource(R.string.hyperfox_b_sync_title)
        }
    } else {
        stringResource(R.string.hyperfox_b_sync_title)
    }

    val subtitle = when {
        !syncState.signedIn -> stringResource(R.string.hyperfox_b_sync_sign_in_prompt)
        syncState.needsReauth -> stringResource(R.string.hyperfox_b_sync_needs_reauth)
        syncState.syncing -> stringResource(R.string.hyperfox_b_sync_syncing)
        syncState.email.isNotBlank() && syncState.email != title -> syncState.email
        else -> stringResource(R.string.hyperfox_b_sync_connected)
    }

    val subtitleColor = when {
        syncState.signedIn && syncState.needsReauth -> MaterialTheme.colorScheme.error
        syncState.signedIn && syncState.syncing -> colors.primary
        else -> colors.onSurfaceVariantSummary
    }

    val deviceCount = syncState.syncedDevices.size
    var avatarLoaded by remember(syncState.avatarUrl) { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(sheetGlassCardColor())
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 64.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("browser_menu_sync_card"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.primary.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            if (syncState.signedIn) {
                if (!avatarLoaded) {
                    val initial = title.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "F"
                    Text(
                        text = initial,
                        fontSize = 16.sp,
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
                            .size(40.dp)
                            .clip(CircleShape),
                    )
                }
            } else {
                Icon(
                    painter = painterResource(R.drawable.icons_account),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                fontSize = 12.5.sp,
                color = subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (syncState.signedIn && !syncState.needsReauth) {
            val badgeText = when {
                syncState.syncing -> stringResource(R.string.hyperfox_sync_syncing)
                deviceCount > 0 -> stringResource(R.string.hyperfox_b_sync_connected_devices, deviceCount)
                else -> stringResource(R.string.sync_on)
            }
            Box(
                modifier = Modifier
                    .clip(Capsule())
                    .background(colors.primary.copy(alpha = 0.12f))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = badgeText,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.primary,
                )
            }
        }

        Icon(
            painter = painterResource(R.drawable.icons_chevron_forward),
            contentDescription = null,
            tint = colors.onSurfaceVariantSummary,
            modifier = Modifier.size(16.dp),
        )
    }
}
