package org.midorinext.android.ui.browser.menu

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import com.aritxonly.teak.common.modal.MiuixBottomSheet
import com.aritxonly.teak.common.modal.SheetHeight
import com.aritxonly.teak.common.modal.TeakAnchoredGlassMenu
import com.kyant.shapes.Capsule
import mozilla.components.concept.engine.translate.Language
import org.midorinext.android.R
import org.midorinext.android.ui.browser.BrowserScreenViewModel.TranslationSheetState
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val TranslationCardShape = TeakContinuousCornerShape(22.dp)

/**
 * Confirmation-first translation sheet using HyperOS 4 MiuixBottomSheet and Miuix controls.
 */
@Composable
fun TranslationSheet(
    state: TranslationSheetState,
    onDismissRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateOfferTranslation: (Boolean) -> Unit,
    onUpdateAlwaysTranslateSource: (Boolean) -> Unit,
    onUpdateNeverTranslateSource: (Boolean) -> Unit,
    onUpdateNeverTranslateSite: (Boolean) -> Unit,
    onTranslate: (fromLanguage: String, toLanguage: String) -> Unit,
    show: Boolean = true,
) {
    var selectedSource by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTarget by rememberSaveable { mutableStateOf<String?>(null) }
    var showQuickSettings by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(show) {
        if (!show) showQuickSettings = false
    }
    LaunchedEffect(state.sourceLanguage, state.sourceLanguages) {
        if (selectedSource !in state.sourceLanguages.map { it.code }) {
            selectedSource = state.sourceLanguage?.takeIf { code ->
                state.sourceLanguages.any { it.code == code }
            } ?: state.sourceLanguages.firstOrNull()?.code
        }
    }
    LaunchedEffect(state.targetLanguage, state.targetLanguages) {
        if (selectedTarget !in state.targetLanguages.map { it.code }) {
            selectedTarget = state.targetLanguage?.takeIf { code ->
                state.targetLanguages.any { it.code == code }
            } ?: state.targetLanguages.firstOrNull()?.code
        }
    }

    val canTranslate = state.enabled &&
        !selectedSource.isNullOrBlank() &&
        !selectedTarget.isNullOrBlank() &&
        !sameLanguage(selectedSource, selectedTarget)
    val colors = MiuixTheme.colorScheme

    MiuixBottomSheet(
        show = show,
        title = stringResource(
            if (showQuickSettings) R.string.browser_translation_quick_title
            else R.string.hyperfox_b_translation_title,
        ),
        startAction = if (showQuickSettings) {
            {
                IconButton(onClick = { showQuickSettings = false }) {
                    Icon(
                        painter = painterResource(R.drawable.icons_arrow_backward),
                        contentDescription = stringResource(R.string.browser_translation_sheet_back),
                        tint = colors.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        } else null,
        endAction = if (!showQuickSettings) {
            {
                IconButton(onClick = { showQuickSettings = true }) {
                    Icon(
                        painter = painterResource(R.drawable.icons_settings),
                        contentDescription = stringResource(R.string.browser_translation_sheet_settings),
                        tint = colors.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        } else null,
        onDismissRequest = onDismissRequest,
        sheetHeight = SheetHeight.MEDIUM,
        contentFadeHeight = 8.dp,
    ) { padding ->
        if (showQuickSettings) {
            QuickTranslationSettings(
                state = state,
                onUpdateOfferTranslation = onUpdateOfferTranslation,
                onUpdateAlwaysTranslateSource = onUpdateAlwaysTranslateSource,
                onUpdateNeverTranslateSource = onUpdateNeverTranslateSource,
                onUpdateNeverTranslateSite = onUpdateNeverTranslateSite,
                onOpenSettings = onOpenSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(padding)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(padding)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(R.string.hyperfox_b_translation_desc),
                    fontSize = 13.5.sp,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(TranslationCardShape)
                        .background(colors.surfaceContainer)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TranslationLanguagePicker(
                        label = stringResource(R.string.browser_translation_sheet_from),
                        selectedCode = selectedSource,
                        languages = state.sourceLanguages,
                        onSelected = { selectedSource = it },
                    )
                    HorizontalDivider(thickness = 0.5.dp, color = colors.dividerLine)
                    TranslationLanguagePicker(
                        label = stringResource(R.string.browser_translation_sheet_to),
                        selectedCode = selectedTarget,
                        languages = state.targetLanguages,
                        onSelected = { selectedTarget = it },
                    )
                }

                if (!canTranslate) {
                    Text(
                        text = stringResource(R.string.browser_translation_sheet_unavailable),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 6.dp),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MiuixButton(
                        onClick = onDismissRequest,
                        modifier = Modifier.weight(1f),
                        colors = MiuixButtonDefaults.buttonColors(
                            color = colors.surfaceVariant,
                            contentColor = colors.onSurface,
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.browser_translation_sheet_not_now),
                            color = colors.onSurface,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    MiuixButton(
                        enabled = canTranslate,
                        modifier = Modifier.weight(1f),
                        onClick = { onTranslate(selectedSource.orEmpty(), selectedTarget.orEmpty()) },
                        colors = MiuixButtonDefaults.buttonColorsPrimary(
                            color = colors.primary,
                            disabledColor = colors.primary.copy(alpha = 0.4f),
                            contentColor = colors.onPrimary,
                            disabledContentColor = colors.onPrimary.copy(alpha = 0.7f),
                        ),
                    ) {
                        Text(
                            text = stringResource(R.string.browser_translate_page),
                            color = if (canTranslate) colors.onPrimary else colors.onPrimary.copy(alpha = 0.7f),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickTranslationSettings(
    state: TranslationSheetState,
    onUpdateOfferTranslation: (Boolean) -> Unit,
    onUpdateAlwaysTranslateSource: (Boolean) -> Unit,
    onUpdateNeverTranslateSource: (Boolean) -> Unit,
    onUpdateNeverTranslateSite: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val sourceName = state.sourceLanguages.firstOrNull { it.code == state.sourceLanguage }
        ?.localizedDisplayName ?: state.sourceLanguage
        ?: stringResource(R.string.browser_translation_sheet_detecting)

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(TranslationCardShape)
                .background(colors.surfaceContainer),
        ) {
            QuickTranslationToggle(
                label = stringResource(R.string.browser_translation_quick_offer),
                checked = state.offerTranslation,
                onCheckedChange = onUpdateOfferTranslation,
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp, color = colors.dividerLine)
            QuickTranslationToggle(
                label = stringResource(R.string.browser_translation_quick_always_source, sourceName),
                checked = state.alwaysTranslateSource,
                onCheckedChange = onUpdateAlwaysTranslateSource,
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp, color = colors.dividerLine)
            QuickTranslationToggle(
                label = stringResource(R.string.browser_translation_quick_never_source, sourceName),
                checked = state.neverTranslateSource,
                onCheckedChange = onUpdateNeverTranslateSource,
            )
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), thickness = 0.5.dp, color = colors.dividerLine)
            QuickTranslationToggle(
                label = stringResource(R.string.browser_translation_quick_never_site),
                checked = state.neverTranslateSite,
                onCheckedChange = onUpdateNeverTranslateSite,
            )
        }

        MiuixButton(
            onClick = onOpenSettings,
            modifier = Modifier.fillMaxWidth(),
            colors = MiuixButtonDefaults.buttonColors(
                color = colors.surfaceContainer,
                contentColor = colors.primary,
            ),
        ) {
            Text(
                text = stringResource(R.string.browser_translation_quick_full_settings),
                color = colors.primary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun QuickTranslationToggle(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            fontSize = 15.sp,
            color = colors.onSurface,
        )
        Spacer(Modifier.width(12.dp))
        MiuixSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun TranslationLanguagePicker(
    label: String,
    selectedCode: String?,
    languages: List<Language>,
    onSelected: (String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }
    var anchorBounds by remember { mutableStateOf(Rect.Zero) }
    val selectedLanguage = languages.firstOrNull { it.code == selectedCode }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.Medium,
            color = colors.onSurface,
        )
        Box(
            modifier = Modifier.onGloballyPositioned { anchorBounds = it.boundsInWindow() },
        ) {
            Row(
                modifier = Modifier
                    .clip(Capsule())
                    .background(colors.surfaceVariant)
                    .clickable(enabled = languages.isNotEmpty(), role = Role.Button) { expanded = true }
                    .heightIn(min = 36.dp)
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = selectedLanguage?.localizedDisplayName ?: selectedCode
                        ?: stringResource(R.string.browser_translation_sheet_detecting),
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Icon(
                    painter = painterResource(R.drawable.icons_chevron_down_small),
                    contentDescription = null,
                    tint = colors.onSurfaceVariantSummary,
                    modifier = Modifier.size(10.dp),
                )
            }
        }
    }

    TeakAnchoredGlassMenu(
        visible = expanded,
        onDismiss = { expanded = false },
        anchorInWindow = anchorBounds,
        minWidth = 200.dp,
        maxHeight = 320.dp,
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            languages.forEach { language ->
                val isSelected = language.code == selectedCode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onSelected(language.code)
                            expanded = false
                        }
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = language.localizedDisplayName ?: language.code,
                        fontSize = 14.5.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) colors.primary else colors.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    if (isSelected) {
                        Icon(
                            painter = painterResource(R.drawable.icons_check),
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun sameLanguage(first: String?, second: String?): Boolean =
    first?.substringBefore('-')?.equals(second?.substringBefore('-'), ignoreCase = true) == true
