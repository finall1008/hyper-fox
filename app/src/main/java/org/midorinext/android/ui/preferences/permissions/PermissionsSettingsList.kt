package org.midorinext.android.ui.preferences.permissions

import android.util.Log
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.aritxonly.teak.common.chrome.TeakLoadingRow
import mozilla.components.concept.engine.permission.SitePermissions
import mozilla.components.concept.engine.permission.SitePermissionsStorage
import org.midorinext.android.R
import org.midorinext.android.ui.preferences.PreferencesViewModel
import org.midorinext.android.ui.theme.HyperDanger
import org.midorinext.android.ui.widgets.HyperAnchoredMenu
import org.midorinext.android.ui.widgets.HyperCard
import org.midorinext.android.ui.widgets.HyperMenuAction
import org.midorinext.android.ui.widgets.HyperSecondaryButton
import org.midorinext.android.ui.widgets.HyperTagPill
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun PermissionsSettingsList(
    viewModel: PreferencesViewModel,
) {
    LaunchedEffect(viewModel) {
        viewModel.ensurePermissionsLoaded()
    }

    val permissions = viewModel.permissions.collectAsLazyPagingItems()
    val colors = MiuixTheme.colorScheme

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (permissions.itemCount > 0) {
            HyperSecondaryButton(
                text = stringResource(R.string.hyperfox_permissions_revoke_all),
                tint = HyperDanger,
                onClick = { viewModel.revokeAllPermissions() },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (permissions.loadState.refresh is LoadState.Loading) {
            TeakLoadingRow()
        } else if (permissions.itemCount == 0 && permissions.loadState.refresh !is LoadState.Error) {
            HyperCard(horizontalMargin = 0.dp) {
                Text(
                    text = stringResource(R.string.hyperfox_permissions_empty),
                    fontSize = 14.sp,
                    color = colors.onBackgroundVariant,
                )
            }
        } else {
            for (index in 0 until permissions.itemCount) {
                permissions[index]?.let { sitePermissions ->
                    PermissionsOriginRow(viewModel, sitePermissions)
                }
            }
        }

        when {
            permissions.loadState.append is LoadState.Loading -> {
                TeakLoadingRow(verticalPadding = 16.dp)
            }
            permissions.loadState.refresh is LoadState.Error -> {
                val error = permissions.loadState.refresh as LoadState.Error
                Log.e("HyperFox_Permissions", "Error refreshing permissions list: ${error.error.message}")
                error.error.localizedMessage?.let {
                    Text(it, color = HyperDanger, fontSize = 13.sp)
                }
            }
            permissions.loadState.append is LoadState.Error -> {
                val error = permissions.loadState.append as LoadState.Error
                Log.e("HyperFox_Permissions", "Error appending permissions list: ${error.error.message}")
                error.error.localizedMessage?.let {
                    Text(it, color = HyperDanger, fontSize = 13.sp)
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun PermissionsOriginRow(
    viewModel: PreferencesViewModel,
    sitePermissions: SitePermissions,
) {
    val colors = MiuixTheme.colorScheme
    var showPermissions by remember { mutableStateOf(false) }

    HyperCard(
        horizontalMargin = 0.dp,
        insideMargin = PaddingValues(0.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showPermissions = !showPermissions }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.icons_internet),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = sitePermissions.origin,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    painter = painterResource(
                        if (showPermissions) R.drawable.icons_chevron_down_small else R.drawable.icons_chevron_forward,
                    ),
                    contentDescription = null,
                    tint = colors.onBackgroundVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            if (showPermissions) {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                PermissionsGrantedRows(viewModel, sitePermissions)
            }
        }
    }
}

@Composable
fun PermissionsGrantedRows(
    viewModel: PreferencesViewModel,
    sitePermissions: SitePermissions,
) {
    val colors = MiuixTheme.colorScheme
    val allowText = stringResource(R.string.hyperfox_permission_allow)
    val blockText = stringResource(R.string.hyperfox_permission_block)
    val askText = stringResource(R.string.hyperfox_permission_ask)

    Column(modifier = Modifier.fillMaxWidth()) {
        SitePermissionsStorage.Permission.entries.forEachIndexed { idx, permission ->
            val currentStatus = sitePermissions[permission]
            val statusLabel = when (currentStatus) {
                SitePermissions.Status.ALLOWED -> allowText
                SitePermissions.Status.BLOCKED -> blockText
                SitePermissions.Status.NO_DECISION -> askText
            }
            val statusTint = when (currentStatus) {
                SitePermissions.Status.ALLOWED -> colors.primary
                SitePermissions.Status.BLOCKED -> HyperDanger
                SitePermissions.Status.NO_DECISION -> colors.onBackgroundVariant
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Text(
                    text = stringResource(permissionLabelRes(permission)),
                    fontSize = 14.sp,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                HyperAnchoredMenu(
                    items = {
                        listOf(
                            HyperMenuAction(
                                label = allowText,
                                checked = currentStatus == SitePermissions.Status.ALLOWED,
                            ) {
                                viewModel.updatePermissions(
                                    sitePermissions,
                                    permission,
                                    SitePermissions.Status.ALLOWED,
                                )
                            },
                            HyperMenuAction(
                                label = blockText,
                                checked = currentStatus == SitePermissions.Status.BLOCKED,
                                danger = currentStatus != SitePermissions.Status.BLOCKED,
                            ) {
                                viewModel.updatePermissions(
                                    sitePermissions,
                                    permission,
                                    SitePermissions.Status.BLOCKED,
                                )
                            },
                        )
                    },
                ) { open ->
                    Box(modifier = Modifier.clickable(onClick = open)) {
                        HyperTagPill(text = statusLabel, tint = statusTint)
                    }
                }
            }
            if (idx < SitePermissionsStorage.Permission.entries.lastIndex) {
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}

private fun permissionLabelRes(permission: SitePermissionsStorage.Permission): Int = when (permission) {
    SitePermissionsStorage.Permission.MICROPHONE -> R.string.hyperfox_permission_microphone
    SitePermissionsStorage.Permission.BLUETOOTH -> R.string.hyperfox_permission_bluetooth
    SitePermissionsStorage.Permission.CAMERA -> R.string.hyperfox_permission_camera
    SitePermissionsStorage.Permission.LOCAL_STORAGE -> R.string.hyperfox_permission_local_storage
    SitePermissionsStorage.Permission.NOTIFICATION -> R.string.hyperfox_permission_notification
    SitePermissionsStorage.Permission.LOCATION -> R.string.hyperfox_permission_location
    SitePermissionsStorage.Permission.AUTOPLAY_AUDIBLE -> R.string.hyperfox_permission_autoplay_audible
    SitePermissionsStorage.Permission.AUTOPLAY_INAUDIBLE -> R.string.hyperfox_permission_autoplay_inaudible
    SitePermissionsStorage.Permission.MEDIA_KEY_SYSTEM_ACCESS -> R.string.hyperfox_permission_drm
    SitePermissionsStorage.Permission.STORAGE_ACCESS -> R.string.hyperfox_permission_storage_access
    SitePermissionsStorage.Permission.LOCAL_DEVICE_ACCESS -> R.string.hyperfox_permission_local_device
    SitePermissionsStorage.Permission.LOCAL_NETWORK_ACCESS -> R.string.hyperfox_permission_local_network
}
