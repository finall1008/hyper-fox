package org.midorinext.android.ui.extensions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aritxonly.teak.common.chrome.TeakLoadingIndicator
import com.aritxonly.teak.common.modal.AlertDialog
import com.aritxonly.teak.common.modal.TextButton
import mozilla.components.browser.state.state.extension.WebExtensionPromptRequest
import mozilla.components.feature.addons.Addon
import org.midorinext.android.R
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ExtensionPrompt(viewModel: ExtensionPromptViewModel = hiltViewModel()) {
    val prompt by viewModel.prompt.collectAsStateWithLifecycle()
    val installing by viewModel.installing.collectAsStateWithLifecycle()
    val failed by viewModel.failed.collectAsStateWithLifecycle()
    val colors = MiuixTheme.colorScheme

    when (val request = prompt) {
        is WebExtensionPromptRequest.InstallationRequested -> {
            AlertDialog(
                show = true,
                onDismissRequest = { viewModel.respond(request, false) },
                miuixTitle = request.name ?: stringResource(R.string.extensions_install),
                renderTextContentInMiuix = true,
                text = {
                    Text(
                        text = stringResource(R.string.extensions_website_install_prompt, request.url),
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = colors.onSurfaceVariantSummary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState()),
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = { viewModel.install(request) },
                        enabled = !installing,
                        miuixText = stringResource(R.string.extensions_install),
                        primary = true,
                    ) {}
                },
                dismissButton = {
                    TextButton(
                        onClick = { viewModel.respond(request, false) },
                        miuixText = stringResource(R.string.cancel),
                    ) {}
                },
            )
        }
        is WebExtensionPromptRequest.AfterInstallation.Permissions -> {
            val context = LocalContext.current
            val permissions = remember(request, context) {
                val (permissions, origins, data) = when (request) {
                    is WebExtensionPromptRequest.AfterInstallation.Permissions.Required ->
                        Triple(request.permissions, request.origins, request.dataCollectionPermissions)
                    is WebExtensionPromptRequest.AfterInstallation.Permissions.Optional ->
                        Triple(request.permissions, request.origins, request.dataCollectionPermissions)
                }
                Addon.localizePermissions(permissions + origins, context) +
                    Addon.localizeDataCollectionPermissions(data, context)
            }
            AlertDialog(
                show = true,
                onDismissRequest = { viewModel.respond(request, false) },
                miuixTitle = request.extension.getMetadata()?.name ?: request.extension.id,
                renderTextContentInMiuix = true,
                text = {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.extensions_permission_prompt),
                            fontSize = 14.sp,
                            color = colors.onSurface,
                        )
                        if (permissions.isEmpty()) {
                            Text(
                                text = stringResource(R.string.extensions_no_permissions),
                                fontSize = 13.5.sp,
                                color = colors.onBackgroundVariant,
                            )
                        } else {
                            permissions.forEach { perm ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("•", fontSize = 13.5.sp, color = colors.primary)
                                    Text(
                                        text = perm,
                                        fontSize = 13.5.sp,
                                        lineHeight = 19.sp,
                                        color = colors.onBackgroundVariant,
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = { viewModel.respond(request, true) },
                        miuixText = stringResource(R.string.extensions_allow),
                        primary = true,
                    ) {}
                },
                dismissButton = {
                    TextButton(
                        onClick = { viewModel.respond(request, false) },
                        miuixText = stringResource(R.string.cancel),
                    ) {}
                },
            )
        }
        else -> if (installing) {
            AlertDialog(
                show = true,
                onDismissRequest = viewModel::cancelInstallation,
                miuixTitle = stringResource(R.string.extensions_installing),
                renderTextContentInMiuix = true,
                text = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        TeakLoadingIndicator(size = 24.dp)
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = viewModel::cancelInstallation,
                        miuixText = stringResource(R.string.cancel),
                    ) {}
                },
            )
        } else if (failed) {
            AlertDialog(
                show = true,
                onDismissRequest = viewModel::clearError,
                miuixTitle = stringResource(R.string.extensions_install_error),
                miuixSummary = stringResource(R.string.extensions_error_action_actionable),
                confirmButton = {
                    TextButton(
                        onClick = viewModel::clearError,
                        miuixText = stringResource(R.string.ok),
                        primary = true,
                    ) {}
                },
            )
        }
    }
}
