package org.midorinext.android.ui.preferences

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.aritxonly.teak.common.chrome.TeakChromeDefaults
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import com.aritxonly.teak.common.chrome.TeakPageScaffold
import com.aritxonly.teak.common.chrome.rememberTeakPageScrollState
import com.aritxonly.teak.common.modal.AlertDialog
import com.aritxonly.teak.common.modal.TextButton
import com.aritxonly.teak.common.settings.TeakSettingsCard
import com.aritxonly.teak.common.settings.TeakSettingsPage
import com.aritxonly.teak.common.settings.TeakSettingsSwitchRow
import kotlinx.coroutines.launch
import mozilla.components.concept.engine.translate.Language
import mozilla.components.concept.engine.translate.LanguageModel
import mozilla.components.concept.engine.translate.LanguageSetting
import mozilla.components.concept.engine.translate.ModelState
import mozilla.components.ui.icons.R as iconsR
import org.midorinext.android.BuildConfig
import org.midorinext.android.R
import org.midorinext.android.newtab.HomeSection
import org.midorinext.android.newtab.HomeWallpaper
import org.midorinext.android.newtab.HomeWallpaperSelection
import org.midorinext.android.preferences.app.AppPreferences
import org.midorinext.android.preferences.app.Appearance
import org.midorinext.android.preferences.app.DownloadRemovalBehavior
import org.midorinext.android.preferences.app.HomeShortcutShape
import org.midorinext.android.preferences.app.PasswordManagerMode
import org.midorinext.android.preferences.app.SearchEnginePreference
import org.midorinext.android.preferences.app.ToolbarPosition
import org.midorinext.android.preferences.app.ToolbarShortcut
import org.midorinext.android.ui.MidoriApplicationViewModel
import org.midorinext.android.ui.browser.isTabletBrowserLayout
import org.midorinext.android.ui.browser.shouldShowTabStrip
import org.midorinext.android.ui.browser.home.HomeWallpaperImage
import org.midorinext.android.ui.browser.home.HomeWallpaperPicker
import org.midorinext.android.ui.browser.home.homeShortcutIconShape
import org.midorinext.android.ui.nav.NavDestination
import org.midorinext.android.ui.preferences.permissions.PermissionsPreference
import org.midorinext.android.ui.preferences.widgets.PreferenceLeadingBadge
import org.midorinext.android.ui.preferences.widgets.PreferenceRadioButtonSelector
import org.midorinext.android.ui.preferences.widgets.PreferenceRadioSelectionPopup
import org.midorinext.android.ui.preferences.widgets.PreferenceRow
import org.midorinext.android.ui.preferences.widgets.PreferenceSelectionPopup
import org.midorinext.android.ui.preferences.widgets.PreferenceToggle
import org.midorinext.android.ui.preferences.widgets.RadioButtonOption
import org.midorinext.android.ui.sync.FirefoxSyncUiState
import org.midorinext.android.ui.sync.LocalFirefoxSyncUiState
import org.midorinext.android.ui.theme.HyperDanger
import org.midorinext.android.ui.theme.HyperFoxMaterialPrefs
import org.midorinext.android.ui.widgets.HtmlText
import org.midorinext.android.ui.widgets.HyperCard
import org.midorinext.android.ui.widgets.HyperSecondaryButton
import org.midorinext.android.ui.widgets.HyperTagPill
import org.midorinext.android.ui.widgets.rememberHyperBackAction
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Slider
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun PreferencesScreen(
    onClose: () -> Unit,
    navigateTo: (NavDestination) -> Unit = {},
    viewModel: PreferencesViewModel = hiltViewModel(),
    applicationViewModel: MidoriApplicationViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val appPrefs by viewModel.appPreferences.collectAsStateWithLifecycle()
    val syncState = LocalFirefoxSyncUiState.current

    PreferenceScreenScaffold(title = stringResource(R.string.settings)) {
        item(key = "sec_sync") {
            Spacer(Modifier.height(8.dp))
            FirefoxAccountEntryCard(
                state = syncState,
                onClick = { navigateTo(NavDestination.FirefoxSync) },
            )
        }

        item(key = "sec_general") {
            TeakSettingsCard(stringResource(R.string.settings_group_general)) {
                SettingsNavRow(
                    label = R.string.search_engine_label,
                    description = selectedEngineName(appPrefs),
                    leadingIcon = R.drawable.icons_search,
                    onClicked = { navigateTo(NavDestination.SearchSettings) },
                )
                PreferenceToggle(
                    label = R.string.open_links_in_apps,
                    leadingIcon = iconsR.drawable.mozac_ic_link_24,
                    value = appPrefs.openLinksInApp,
                    onValueChange = viewModel::updateOpenLinksInApp,
                )
                DefaultBrowserPreference()
                SettingsNavRow(
                    label = R.string.pwa_manage_title,
                    description = stringResource(R.string.pwa_manage_summary),
                    leadingIcon = R.drawable.icons_grid,
                    onClicked = { navigateTo(NavDestination.WebApps) },
                )
            }
        }

        item(key = "sec_appearance") {
            TeakSettingsCard(stringResource(R.string.appearance_label)) {
                SettingsNavRow(
                    label = R.string.settings_customize_title,
                    description = stringResource(R.string.settings_customize_summary),
                    leadingIcon = R.drawable.icons_wallpaper,
                    onClicked = { navigateTo(NavDestination.CustomizeSettings) },
                )
                SettingsNavRow(
                    label = R.string.settings_homepage_title,
                    description = stringResource(R.string.settings_homepage_summary),
                    leadingIcon = R.drawable.icons_home,
                    onClicked = { navigateTo(NavDestination.HomepageSettings) },
                )
                SettingsNavRow(
                    label = R.string.settings_accessibility_title,
                    description = accessibilitySummary(appPrefs),
                    leadingIcon = iconsR.drawable.mozac_ic_accessibility_24,
                    onClicked = { navigateTo(NavDestination.AccessibilitySettings) },
                )
            }
        }

        item(key = "sec_privacy") {
            TeakSettingsCard(stringResource(R.string.settings_group_privacy)) {
                SettingsNavRow(
                    label = R.string.privacy_settings,
                    description = stringResource(R.string.preferences_privacy_summary),
                    leadingIcon = R.drawable.icons_lock,
                    onClicked = { navigateTo(NavDestination.Privacy) },
                )
                SettingsNavRow(
                    label = R.string.adblock_settings_title,
                    description = stringResource(R.string.adblock_settings_summary),
                    leadingIcon = iconsR.drawable.mozac_ic_shield_checkmark_24,
                    onClicked = { navigateTo(NavDestination.AdBlockSettings) },
                )
                PermissionsPreference(viewModel)
                ClearDataPreference(viewModel, applicationViewModel)
                PreferenceToggle(
                    label = R.string.clear_data_on_quit_label,
                    leadingIcon = R.drawable.icons_power,
                    description = if (appPrefs.clearDataOnQuit) R.string.clear_data_on_quit_description else null,
                    value = appPrefs.clearDataOnQuit,
                    onValueChange = viewModel::updateClearDataOnQuit,
                )
            }
        }

        item(key = "sec_saved_data") {
            TeakSettingsCard(stringResource(R.string.settings_group_saved_data)) {
                SettingsNavRow(
                    label = R.string.settings_passwords_title,
                    description = passwordSummary(appPrefs),
                    leadingIcon = R.drawable.icons_password,
                    onClicked = { navigateTo(NavDestination.PasswordSettings) },
                )
                SettingsNavRow(
                    label = R.string.settings_autofill_title,
                    description = autofillSummary(appPrefs),
                    leadingIcon = iconsR.drawable.mozac_ic_clipboard_24,
                    onClicked = { navigateTo(NavDestination.AutofillSettings) },
                )
                PreferenceToggle(
                    label = R.string.settings_bookmarks_current_tab,
                    leadingIcon = R.drawable.icons_bookmark,
                    description = R.string.settings_bookmarks_current_tab_summary,
                    value = appPrefs.openBookmarksInCurrentTab,
                    onValueChange = viewModel::updateOpenBookmarksInCurrentTab,
                )
            }
        }

        item(key = "sec_language") {
            TeakSettingsCard(stringResource(R.string.settings_group_langue)) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    SettingsNavRow(
                        label = R.string.settings_app_language,
                        description = stringResource(R.string.settings_app_language_summary),
                        leadingIcon = iconsR.drawable.mozac_ic_translate_24,
                        trailingIcon = R.drawable.icons_open,
                        onClicked = {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_APP_LOCALE_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null),
                                ),
                            )
                        },
                    )
                }
                SettingsNavRow(
                    label = R.string.settings_translations_title,
                    description = stringResource(R.string.settings_translations_summary),
                    leadingIcon = R.drawable.icons_internet,
                    onClicked = { navigateTo(NavDestination.TranslationSettings) },
                )
            }
        }

        item(key = "sec_device") {
            TeakSettingsCard(stringResource(R.string.settings_group_device)) {
                DownloadFolderPreference(appPrefs.downloadDirectoryUri, viewModel::updateDownloadDirectoryUri)
                SettingsNavRow(
                    label = R.string.settings_downloads_title,
                    description = stringResource(R.string.settings_downloads_summary),
                    leadingIcon = R.drawable.icons_download,
                    onClicked = { navigateTo(NavDestination.DownloadSettings) },
                )
                NotificationSettingsPreference()
            }
        }

        item(key = "sec_about") {
            TeakSettingsCard(stringResource(R.string.settings_group_about)) {
                AppDetailsPreference()
                PreferenceSelectionPopup(
                    label = R.string.licence_label,
                    leadingIcon = iconsR.drawable.mozac_ic_reader_view_24,
                    popupContent = {
                        HtmlText(
                            html = stringResource(id = R.string.settings_licence_content),
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    },
                    fullscreenPopup = true,
                )
            }
        }

        if (BuildConfig.DEBUG) {
            item(key = "sec_debug") {
                TeakSettingsCard(stringResource(R.string.settings_tests_label)) {
                    SettingsNavRow(
                        label = R.string.settings_tests_prompts_label,
                        leadingIcon = iconsR.drawable.mozac_ic_debug_drawer_24,
                        trailingIcon = R.drawable.icons_open,
                        onClicked = {
                            viewModel.openTestTabUseCase("prompts")
                            onClose()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun FirefoxAccountEntryCard(
    state: FirefoxSyncUiState,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val title = if (state.signedIn) {
        state.displayName.ifBlank { state.email.ifBlank { stringResource(R.string.hyperfox_sync_default_name) } }
    } else {
        stringResource(R.string.hyperfox_sync_title)
    }
    val subtitle = when {
        !state.signedIn -> stringResource(R.string.hyperfox_sync_signed_out_summary)
        state.needsReauth -> stringResource(R.string.hyperfox_sync_reauth_needed)
        state.syncing -> stringResource(R.string.hyperfox_sync_syncing)
        state.email.isNotBlank() -> state.email
        state.lastSyncedAtMs > 0L -> DateUtils.getRelativeTimeSpanString(state.lastSyncedAtMs).toString()
        else -> stringResource(R.string.hyperfox_sync_never_synced)
    }
    var avatarLoaded by remember(state.avatarUrl) { mutableStateOf(false) }

    HyperCard(
        horizontalMargin = 0.dp,
        insideMargin = PaddingValues(16.dp),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colors.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                if (state.signedIn) {
                    if (!avatarLoaded) {
                        Text(
                            text = title.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "F",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.primary,
                        )
                    }
                    if (!state.avatarUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = state.avatarUrl,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            onSuccess = { avatarLoaded = true },
                            onError = { avatarLoaded = false },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                } else {
                    Icon(
                        painter = painterResource(R.drawable.icons_account),
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = title,
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (state.signedIn && !state.needsReauth) {
                        HyperTagPill(
                            text = if (state.syncing) stringResource(R.string.hyperfox_sync_syncing) else stringResource(R.string.sync_on),
                            tint = colors.primary,
                        )
                    }
                }
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = if (state.needsReauth) HyperDanger else colors.onBackgroundVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Icon(
                painter = painterResource(R.drawable.icons_chevron_forward),
                contentDescription = null,
                tint = colors.onBackgroundVariant,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

internal fun searchEngineNameResource(engine: SearchEnginePreference): Int = when (engine) {
    SearchEnginePreference.ECOSIA -> R.string.search_engine_ecosia
    SearchEnginePreference.QWANT -> R.string.search_engine_qwant
    SearchEnginePreference.STARTPAGE -> R.string.search_engine_startpage
    SearchEnginePreference.BING -> R.string.search_engine_bing
    SearchEnginePreference.GOOGLE -> R.string.search_engine_google
    SearchEnginePreference.DUCKDUCKGO -> R.string.search_engine_duckduckgo
    SearchEnginePreference.ASTIANGO, SearchEnginePreference.UNRECOGNIZED -> R.string.search_engine_astiango
}

@Composable
internal fun searchEngineName(engine: SearchEnginePreference): String =
    stringResource(searchEngineNameResource(engine))

@Composable
fun HomepageSettingsScreen(viewModel: PreferencesViewModel = hiltViewModel()) {
    val preferences by viewModel.appPreferences.collectAsStateWithLifecycle()
    val customWallpapers by viewModel.customWallpapers.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    var showWallpapers by rememberSaveable { mutableStateOf(false) }
    var importError by remember { mutableStateOf(false) }
    val wallpaperId = preferences.homeWallpaperId
    val isCustomWallpaper = HomeWallpaperSelection.isCustomId(wallpaperId)
    val currentCustomFile = remember(wallpaperId, customWallpapers) {
        customWallpapers.firstOrNull { it.id == wallpaperId }?.file
            ?: viewModel.resolveCustomWallpaperFile(wallpaperId)
    }
    val builtInWallpaper = HomeWallpaper.fromId(wallpaperId)
    val wallpaperDescription = if (isCustomWallpaper && currentCustomFile != null) {
        stringResource(R.string.home_wallpaper_custom_name)
    } else {
        stringResource(builtInWallpaper.title)
    }
    val galleryPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            importError = false
            runCatching { viewModel.importAndApplyCustomWallpaper(uri) }
                .onFailure { importError = true }
        }
    }

    PreferenceScreenScaffold(title = stringResource(R.string.settings_homepage_title)) {
        item(key = "home_wallpaper") {
            TeakSettingsCard {
                PreferenceRow(
                    label = R.string.home_wallpaper_title,
                    description = wallpaperDescription,
                    modifier = Modifier.testTag("home_wallpaper_settings"),
                    trailing = {
                        HomeWallpaperImage(
                            wallpaperId = wallpaperId,
                            customFile = currentCustomFile,
                            modifier = Modifier
                                .size(width = 76.dp, height = 52.dp)
                                .clip(TeakContinuousCornerShape(12.dp)),
                            thumbnail = true,
                        )
                    },
                    onClicked = { showWallpapers = true },
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                PreferenceRow(
                    label = R.string.home_wallpaper_add_from_gallery,
                    description = stringResource(
                        if (importError) R.string.home_wallpaper_import_error
                        else R.string.home_wallpaper_add_from_gallery_desc,
                    ),
                    leadingIcon = R.drawable.icons_wallpaper,
                    modifier = Modifier.testTag("home_wallpaper_pick_custom"),
                    onClicked = {
                        importError = false
                        galleryPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                )
            }
        }

        item(key = "home_icon_shape") {
            TeakSettingsCard(stringResource(R.string.home_icon_shape)) {
                HomeShortcutShapeSelector(
                    value = preferences.homeShortcutShape,
                    onValueChange = viewModel::updateHomeShortcutShape,
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                HomeAppearanceToggle(
                    label = R.string.home_large_icons,
                    value = preferences.homeLargeShortcuts,
                    testTag = "home_large_icons",
                    onValueChange = viewModel::updateHomeLargeShortcuts,
                )
                HomeAppearanceToggle(
                    label = R.string.home_show_add_shortcut,
                    value = !preferences.hideHomeAddShortcut,
                    testTag = "home_show_add_shortcut",
                    onValueChange = viewModel::updateHomeAddShortcut,
                )
                HomeAppearanceToggle(
                    label = R.string.home_show_logo,
                    value = !preferences.hideHomeLogo,
                    testTag = "home_show_logo",
                    onValueChange = viewModel::updateHomeLogo,
                )
                HomeAppearanceToggle(
                    label = R.string.home_show_customize_shortcut,
                    value = !preferences.hideHomeCustomizeShortcut,
                    testTag = "home_show_customize_shortcut",
                    onValueChange = viewModel::updateHomeCustomizeShortcut,
                )
            }
        }

        item(key = "home_sections") {
            TeakSettingsCard(stringResource(R.string.settings_homepage_sections)) {
                PreferenceToggle(
                    label = R.string.home_shortcuts,
                    value = !preferences.hideHomeShortcuts,
                    onValueChange = { viewModel.updateHomeSection(HomeSection.SHORTCUTS, it) },
                )
                PreferenceToggle(
                    label = R.string.home_continue,
                    value = !preferences.hideHomeContinue,
                    onValueChange = { viewModel.updateHomeSection(HomeSection.CONTINUE, it) },
                )
                PreferenceToggle(
                    label = R.string.home_recent_visits,
                    value = !preferences.hideHomeRecentVisits,
                    onValueChange = { viewModel.updateHomeSection(HomeSection.RECENT_VISITS, it) },
                )
                PreferenceToggle(
                    label = R.string.native_blocker_title,
                    value = !preferences.hideHomePrivacy,
                    onValueChange = { viewModel.updateHomeSection(HomeSection.PRIVACY, it) },
                )
                PreferenceToggle(
                    label = R.string.home_blank_tab,
                    value = preferences.openBlankNewTab,
                    onValueChange = viewModel::updateOpenBlankNewTab,
                )
            }
        }
    }

    if (showWallpapers) {
        HomeWallpaperPicker(
            current = builtInWallpaper,
            selectedId = wallpaperId,
            customWallpapers = customWallpapers,
            onDismiss = { showWallpapers = false },
            onApply = viewModel::updateHomeWallpaper,
            onApplyId = viewModel::updateHomeWallpaperId,
            onImportCustom = viewModel::importCustomWallpaper,
            onDeleteCustom = viewModel::deleteCustomWallpaper,
        )
    }
}

@Composable
private fun HomeShortcutShapeSelector(
    value: HomeShortcutShape,
    onValueChange: (HomeShortcutShape) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val options = listOf(
        Triple(HomeShortcutShape.HOME_SHORTCUT_CIRCLE, R.string.home_shape_circle, "home_shape_circle"),
        Triple(HomeShortcutShape.HOME_SHORTCUT_ROUNDED, R.string.home_shape_rounded, "home_shape_rounded"),
        Triple(HomeShortcutShape.HOME_SHORTCUT_SQUARE, R.string.home_shape_square, "home_shape_square"),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup()
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        options.forEach { (shape, label, testTag) ->
            val selected = value == shape ||
                (value == HomeShortcutShape.UNRECOGNIZED && shape == HomeShortcutShape.HOME_SHORTCUT_ROUNDED)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(TeakContinuousCornerShape(16.dp))
                    .background(if (selected) colors.primary.copy(alpha = 0.08f) else Color.Transparent)
                    .border(
                        width = 1.8.dp,
                        color = if (selected) colors.primary else colors.dividerLine,
                        shape = TeakContinuousCornerShape(16.dp),
                    )
                    .selectable(
                        selected = selected,
                        role = Role.RadioButton,
                        onClick = { onValueChange(shape) },
                    )
                    .testTag(testTag)
                    .padding(horizontal = 6.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    modifier = Modifier.size(44.dp),
                    shape = homeShortcutIconShape(shape),
                    color = colors.primary.copy(alpha = 0.14f),
                    contentColor = colors.primary,
                    border = BorderStroke(1.dp, colors.primary),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.icons_home),
                        contentDescription = null,
                        modifier = Modifier.padding(10.dp),
                    )
                }
                Text(
                    text = stringResource(label),
                    fontSize = 12.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (selected) colors.primary else colors.onSurface,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun HomeAppearanceToggle(
    @StringRes label: Int,
    value: Boolean,
    testTag: String,
    onValueChange: (Boolean) -> Unit,
) {
    BasicComponent(
        title = stringResource(label),
        endActions = {
            Switch(
                checked = value,
                onCheckedChange = onValueChange,
            )
        },
        onClick = { onValueChange(!value) },
        modifier = Modifier.testTag(testTag),
    )
}

private val toolbarShortcutOptions = listOf(
    RadioButtonOption(ToolbarShortcut.TOOLBAR_SHORTCUT_NEW_TAB, R.string.shortcut_new_tab) {
        Icon(painterResource(R.drawable.icons_add_tab), null, modifier = Modifier.size(22.dp))
    },
    RadioButtonOption(ToolbarShortcut.TOOLBAR_SHORTCUT_SHARE, R.string.shortcut_share) {
        Icon(painterResource(R.drawable.icons_share), null, modifier = Modifier.size(22.dp))
    },
    RadioButtonOption(ToolbarShortcut.TOOLBAR_SHORTCUT_BOOKMARK, R.string.shortcut_bookmark) {
        Icon(painterResource(R.drawable.icons_add_bookmark), null, modifier = Modifier.size(22.dp))
    },
    RadioButtonOption(ToolbarShortcut.TOOLBAR_SHORTCUT_HOMEPAGE, R.string.shortcut_homepage) {
        Icon(painterResource(R.drawable.icons_home), null, modifier = Modifier.size(22.dp))
    },
    RadioButtonOption(ToolbarShortcut.TOOLBAR_SHORTCUT_BACK, R.string.shortcut_back) {
        Icon(painterResource(R.drawable.icons_arrow_backward), null, modifier = Modifier.size(22.dp))
    },
    RadioButtonOption(ToolbarShortcut.TOOLBAR_SHORTCUT_SUMMARIZE, R.string.shortcut_summarize) {
        Icon(painterResource(R.drawable.icons_summarize), null, modifier = Modifier.size(22.dp))
    },
    RadioButtonOption(ToolbarShortcut.TOOLBAR_SHORTCUT_NONE, R.string.shortcut_none) {
        Icon(painterResource(R.drawable.icons_close_circled), null, modifier = Modifier.size(22.dp))
    },
)

@Composable
fun ToolbarShortcutSettingsScreen(viewModel: PreferencesViewModel = hiltViewModel()) {
    val appPrefs by viewModel.appPreferences.collectAsStateWithLifecycle()
    PreferenceScreenScaffold(title = stringResource(R.string.settings_toolbar_shortcut)) {
        item(key = "toolbar_shortcuts") {
            TeakSettingsCard {
                PreferenceRadioButtonSelector(
                    options = toolbarShortcutOptions,
                    value = appPrefs.toolbarShortcut,
                    onValueChange = viewModel::updateToolbarShortcut,
                )
            }
        }
    }
}

@Composable
fun CustomizeSettingsScreen(viewModel: PreferencesViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val appPrefs by viewModel.appPreferences.collectAsStateWithLifecycle()
    val liquidGlassEnabled = HyperFoxMaterialPrefs.liquidGlassEnabled

    PreferenceScreenScaffold(title = stringResource(R.string.settings_customize_title)) {
        item(key = "sec_theme") {
            TeakSettingsCard(stringResource(R.string.appearance_label)) {
                PreferenceRadioSelectionPopup(
                    label = R.string.appearance_label,
                    options = remember {
                        listOf(
                            RadioButtonOption(Appearance.LIGHT, R.string.available_appearance_light),
                            RadioButtonOption(Appearance.DARK, R.string.available_appearance_dark),
                            RadioButtonOption(Appearance.SYSTEM_SETTINGS, R.string.available_appearance_system),
                        )
                    },
                    value = appPrefs.appearance,
                    onValueChange = viewModel::updateAppearance,
                )
                TeakSettingsSwitchRow(
                    title = stringResource(R.string.hyperfox_liquid_glass_title),
                    description = stringResource(R.string.hyperfox_liquid_glass_summary),
                    checked = liquidGlassEnabled,
                    onCheckedChange = { HyperFoxMaterialPrefs.setLiquidGlassEnabled(context, it) },
                )
                PreferenceToggle(
                    label = R.string.force_dark_website_colors,
                    value = appPrefs.forceDarkWebsiteColors,
                    onValueChange = viewModel::updateForceDarkWebsiteColors,
                )
            }
        }

        item(key = "sec_toolbar") {
            TeakSettingsCard(stringResource(R.string.toolbar_position_label)) {
                PreferenceRadioSelectionPopup(
                    label = R.string.toolbar_position_label,
                    options = remember {
                        listOf(
                            RadioButtonOption(ToolbarPosition.TOP, R.string.available_toolbar_position_top),
                            RadioButtonOption(ToolbarPosition.BOTTOM, R.string.available_toolbar_position_bottom),
                        )
                    },
                    value = appPrefs.toolbarPosition,
                    onValueChange = viewModel::updateToolbarPosition,
                )
                TabsViewPreference(
                    value = appPrefs.tabsView,
                    onValueChange = viewModel::updateTabsView,
                )
                val isTablet = isTabletBrowserLayout()
                val tabStripEnabled = shouldShowTabStrip(appPrefs, isTablet)
                PreferenceToggle(
                    label = R.string.tab_strip_label,
                    description = if (isTablet) R.string.tab_strip_description_tablet else R.string.tab_strip_description,
                    value = tabStripEnabled,
                    onValueChange = viewModel::updateShowTabStrip,
                )
                if (tabStripEnabled) {
                    PreferenceToggle(
                        label = R.string.compact_tab_strip_label,
                        description = R.string.compact_tab_strip_description,
                        value = appPrefs.compactTabStrip,
                        onValueChange = viewModel::updateCompactTabStrip,
                    )
                }
                PreferenceToggle(
                    label = R.string.close_tabs_on_exit_label,
                    description = R.string.close_tabs_on_exit_description,
                    value = appPrefs.closeTabsOnExit,
                    onValueChange = viewModel::updateCloseTabsOnExit,
                )
            }
        }

        item(key = "sec_shortcut") {
            TeakSettingsCard(stringResource(R.string.settings_customize_shortcut)) {
                PreferenceRadioSelectionPopup(
                    label = R.string.settings_toolbar_shortcut,
                    options = toolbarShortcutOptions,
                    value = appPrefs.toolbarShortcut,
                    onValueChange = viewModel::updateToolbarShortcut,
                )
            }
        }

        item(key = "sec_gestures") {
            TeakSettingsCard(stringResource(R.string.settings_customize_gestures)) {
                PreferenceToggle(
                    label = R.string.settings_pull_to_refresh,
                    value = appPrefs.pullToRefreshEnabled,
                    onValueChange = viewModel::updatePullToRefreshEnabled,
                )
                PreferenceToggle(
                    label = R.string.hide_toolbar_on_scroll_label,
                    value = appPrefs.hideToolbarOnScroll,
                    onValueChange = viewModel::updateHideToolbarOnScroll,
                )
                PreferenceToggle(
                    label = R.string.settings_swipe_address_bar_to_switch_tabs,
                    value = appPrefs.swipeAddressBarToSwitchTabsEnabled,
                    onValueChange = viewModel::updateSwipeAddressBarToSwitchTabsEnabled,
                )
                PreferenceToggle(
                    label = R.string.settings_swipe_toolbar_to_show_tabs,
                    value = appPrefs.swipeToolbarToShowTabsEnabled,
                    onValueChange = viewModel::updateSwipeToolbarToShowTabsEnabled,
                )
                PreferenceToggle(
                    label = R.string.settings_shake_to_summarize,
                    description = R.string.settings_shake_to_summarize_summary,
                    value = appPrefs.shakeToSummarizeEnabled,
                    onValueChange = viewModel::updateShakeToSummarizeEnabled,
                )
            }
        }
    }
}

@Composable
fun DownloadSettingsScreen(viewModel: PreferencesViewModel = hiltViewModel()) {
    val appPrefs by viewModel.appPreferences.collectAsStateWithLifecycle()

    PreferenceScreenScaffold(title = stringResource(R.string.settings_downloads_title)) {
        item(key = "dl_storage") {
            TeakSettingsCard(stringResource(R.string.download_settings_file_storage)) {
                DownloadFolderPreference(
                    savedDirectoryUri = appPrefs.downloadDirectoryUri,
                    onDirectoryChanged = viewModel::updateDownloadDirectoryUri,
                    showDefaultAction = true,
                )
                PreferenceToggle(
                    label = R.string.download_wifi_only,
                    description = R.string.download_wifi_only_summary,
                    value = appPrefs.downloadWifiOnly,
                    onValueChange = viewModel::updateDownloadWifiOnly,
                )
            }
        }

        item(key = "dl_behavior") {
            TeakSettingsCard(stringResource(R.string.download_settings_delete_or_remove)) {
                PreferenceRadioSelectionPopup(
                    label = R.string.download_settings_delete_or_remove,
                    options = remember {
                        listOf(
                            RadioButtonOption(
                                DownloadRemovalBehavior.DOWNLOAD_REMOVAL_DELETE_FROM_DEVICE,
                                R.string.download_removal_delete_from_device,
                            ),
                            RadioButtonOption(
                                DownloadRemovalBehavior.DOWNLOAD_REMOVAL_REMOVE_FROM_HISTORY,
                                R.string.download_removal_remove_from_history,
                            ),
                            RadioButtonOption(
                                DownloadRemovalBehavior.DOWNLOAD_REMOVAL_ASK,
                                R.string.download_removal_ask,
                            ),
                        )
                    },
                    value = appPrefs.downloadRemovalBehavior,
                    onValueChange = viewModel::updateDownloadRemovalBehavior,
                )
                PreferenceToggle(
                    label = R.string.download_manage_with_other_app,
                    description = R.string.download_manage_with_other_app_summary,
                    value = appPrefs.manageDownloadsWithOtherApp,
                    onValueChange = viewModel::updateManageDownloadsWithOtherApp,
                )
            }
        }
    }
}

internal fun resolvePasswordManagerMode(mode: PasswordManagerMode): PasswordManagerMode =
    when (mode) {
        PasswordManagerMode.PASSWORD_MANAGER_BUILTIN_SYNC -> PasswordManagerMode.PASSWORD_MANAGER_BUILTIN_SYNC
        else -> PasswordManagerMode.PASSWORD_MANAGER_SYSTEM_AUTOFILL
    }

internal fun openSystemAutofillOrCredentialSettings(context: Context) {
    val intents = listOf(
        Intent("android.settings.CREDENTIAL_PROVIDER"),
        Intent(Settings.ACTION_REQUEST_SET_AUTOFILL_SERVICE).apply {
            data = Uri.parse("package:${context.packageName}")
        },
        Intent(Settings.ACTION_SETTINGS),
    )
    for (intent in intents) {
        val launched = runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess
        if (launched) return
    }
}

@Composable
internal fun PasswordManagerModeSelectorCard(
    currentMode: PasswordManagerMode,
    onSelectMode: (PasswordManagerMode) -> Unit,
) {
    val resolved = resolvePasswordManagerMode(currentMode)
    TeakSettingsCard(stringResource(R.string.hyperfox_pwd_mode_section)) {
        PasswordModeOptionRow(
            title = stringResource(R.string.hyperfox_pwd_mode_system_title),
            description = stringResource(R.string.hyperfox_pwd_mode_system_desc),
            badge = stringResource(R.string.hyperfox_pwd_mode_recommended_badge),
            selected = resolved == PasswordManagerMode.PASSWORD_MANAGER_SYSTEM_AUTOFILL,
            onClick = { onSelectMode(PasswordManagerMode.PASSWORD_MANAGER_SYSTEM_AUTOFILL) },
        )
        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
        PasswordModeOptionRow(
            title = stringResource(R.string.hyperfox_pwd_mode_builtin_title),
            description = stringResource(R.string.hyperfox_pwd_mode_builtin_desc),
            badge = null,
            selected = resolved == PasswordManagerMode.PASSWORD_MANAGER_BUILTIN_SYNC,
            onClick = { onSelectMode(PasswordManagerMode.PASSWORD_MANAGER_BUILTIN_SYNC) },
        )
    }
}

@Composable
private fun PasswordModeOptionRow(
    title: String,
    description: String,
    badge: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = title,
                    fontSize = 15.5.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (selected) colors.primary else colors.onSurface,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (!badge.isNullOrBlank()) {
                    HyperTagPill(text = badge, tint = colors.primary)
                }
            }
            Text(
                text = description,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = colors.onBackgroundVariant,
            )
        }
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(if (selected) colors.primary else Color.Transparent)
                .border(
                    width = if (selected) 0.dp else 1.8.dp,
                    color = if (selected) Color.Transparent else colors.outline,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    painter = painterResource(R.drawable.icons_check),
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
fun PasswordSettingsScreen(
    navigateTo: (NavDestination) -> Unit = {},
    viewModel: PreferencesViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val appPrefs by viewModel.appPreferences.collectAsStateWithLifecycle()
    val resolvedMode = resolvePasswordManagerMode(appPrefs.passwordManagerMode)
    val colors = MiuixTheme.colorScheme

    PreferenceScreenScaffold(title = stringResource(R.string.settings_passwords_title)) {
        item(key = "pwd_mode") {
            PasswordManagerModeSelectorCard(
                currentMode = resolvedMode,
                onSelectMode = viewModel::updatePasswordManagerMode,
            )
        }

        item(key = "pwd_system") {
            TeakSettingsCard(stringResource(R.string.hyperfox_pwd_system_settings_section)) {
                SettingsNavRow(
                    label = R.string.hyperfox_pwd_open_autofill_settings,
                    description = stringResource(R.string.hyperfox_pwd_open_autofill_settings_desc),
                    leadingIcon = R.drawable.icons_password,
                    trailingIcon = R.drawable.icons_open,
                    onClicked = { openSystemAutofillOrCredentialSettings(context) },
                )
            }
        }

        if (resolvedMode == PasswordManagerMode.PASSWORD_MANAGER_SYSTEM_AUTOFILL) {
            item(key = "pwd_system_hint") {
                Spacer(Modifier.height(12.dp))
                HyperCard(horizontalMargin = 0.dp) {
                    Text(
                        text = stringResource(R.string.hyperfox_pwd_system_vault_hint),
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                        color = colors.onBackgroundVariant,
                    )
                }
            }
        } else {
            item(key = "pwd_builtin") {
                TeakSettingsCard(stringResource(R.string.settings_passwords_title)) {
                    PreferenceToggle(
                        label = R.string.settings_save_passwords,
                        description = R.string.settings_save_passwords_desc,
                        value = appPrefs.savePasswordsEnabled,
                        onValueChange = viewModel::updateSavePasswordsEnabled,
                    )
                    PreferenceToggle(
                        label = R.string.settings_password_autofill,
                        description = R.string.settings_password_autofill_desc,
                        value = appPrefs.passwordAutofillEnabled,
                        onValueChange = viewModel::updatePasswordAutofillEnabled,
                    )
                }
            }
        }

        item(key = "pwd_manage") {
            TeakSettingsCard(stringResource(R.string.settings_passwords_manage)) {
                SettingsNavRow(
                    label = R.string.settings_saved_passwords,
                    description = stringResource(R.string.settings_saved_passwords_secure_desc),
                    leadingIcon = R.drawable.icons_lock,
                    onClicked = { navigateTo(NavDestination.SavedPasswords) },
                )
            }
        }
    }
}

@Composable
fun AutofillSettingsScreen(
    navigateTo: (NavDestination) -> Unit = {},
    viewModel: PreferencesViewModel = hiltViewModel(),
) {
    val appPrefs by viewModel.appPreferences.collectAsStateWithLifecycle()
    PreferenceScreenScaffold(title = stringResource(R.string.settings_autofill_title)) {
        item(key = "autofill_addresses") {
            TeakSettingsCard(stringResource(R.string.settings_autofill_addresses)) {
                PreferenceToggle(
                    label = R.string.settings_autofill_save_addresses,
                    description = R.string.settings_autofill_save_addresses_desc,
                    value = appPrefs.autofillAddressesEnabled,
                    onValueChange = viewModel::updateAutofillAddressesEnabled,
                )
                SettingsNavRow(
                    label = R.string.settings_autofill_add_address,
                    description = stringResource(R.string.settings_autofill_manage_secure_desc),
                    onClicked = { navigateTo(NavDestination.SavedAutofill) },
                )
            }
        }

        item(key = "autofill_cards") {
            TeakSettingsCard(stringResource(R.string.settings_autofill_cards)) {
                PreferenceToggle(
                    label = R.string.settings_autofill_save_cards,
                    description = R.string.settings_autofill_save_cards_desc,
                    value = appPrefs.autofillCardsEnabled,
                    onValueChange = viewModel::updateAutofillCardsEnabled,
                )
                if (appPrefs.autofillCardsEnabled && org.midorinext.android.mozac.Gecko161Features.supportsSecurityCode) {
                    PreferenceToggle(
                        label = R.string.card_security_code_setting,
                        description = R.string.card_security_code_note,
                        value = appPrefs.promptCardSecurityCode,
                        onValueChange = viewModel::updatePromptCardSecurityCode,
                    )
                } else if (!org.midorinext.android.mozac.Gecko161Features.supportsSecurityCode) {
                    PreferenceRow(
                        label = R.string.card_security_code_setting,
                        description = stringResource(R.string.card_security_code_unavailable),
                    )
                }
                SettingsNavRow(
                    label = R.string.settings_autofill_add_card,
                    description = stringResource(R.string.settings_autofill_manage_secure_desc),
                    onClicked = { navigateTo(NavDestination.SavedAutofill) },
                )
            }
        }
    }
}

@Composable
fun AccessibilitySettingsScreen(viewModel: PreferencesViewModel = hiltViewModel()) {
    val appPrefs by viewModel.appPreferences.collectAsStateWithLifecycle()
    val colors = MiuixTheme.colorScheme
    PreferenceScreenScaffold(title = stringResource(R.string.settings_accessibility_title)) {
        item(key = "a11y_font") {
            TeakSettingsCard(stringResource(R.string.settings_accessibility_font_size)) {
                PreferenceToggle(
                    label = R.string.settings_accessibility_auto_font,
                    description = R.string.settings_accessibility_auto_font_desc,
                    value = appPrefs.accessibilityAutomaticFontSizing,
                    onValueChange = viewModel::updateAccessibilityAutomaticFontSizing,
                )
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.settings_accessibility_font_size),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = colors.onSurface,
                        )
                        Text(
                            text = stringResource(
                                R.string.settings_accessibility_font_percent,
                                appPrefs.accessibilityFontScale,
                            ),
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.primary,
                        )
                    }
                    Slider(
                        value = appPrefs.accessibilityFontScale.coerceIn(80, 150).toFloat(),
                        onValueChange = { viewModel.updateAccessibilityFontScale(it.toInt()) },
                        valueRange = 80f..150f,
                        steps = 6,
                        enabled = !appPrefs.accessibilityAutomaticFontSizing,
                    )
                    Text(
                        text = stringResource(
                            if (appPrefs.accessibilityAutomaticFontSizing) {
                                R.string.settings_accessibility_font_disabled_hint
                            } else {
                                R.string.settings_accessibility_font_reload_hint
                            },
                        ),
                        fontSize = 12.5.sp,
                        color = colors.onBackgroundVariant,
                    )
                    if (!appPrefs.accessibilityAutomaticFontSizing && appPrefs.accessibilityFontScale != 100) {
                        HyperSecondaryButton(
                            text = stringResource(R.string.settings_accessibility_font_reset),
                            onClick = { viewModel.updateAccessibilityFontScale(100) },
                        )
                    }
                }
            }
        }

        item(key = "a11y_zoom") {
            TeakSettingsCard {
                PreferenceToggle(
                    label = R.string.settings_accessibility_force_zoom,
                    description = R.string.settings_accessibility_force_zoom_desc,
                    value = appPrefs.accessibilityForceZoomEnabled,
                    onValueChange = viewModel::updateAccessibilityForceZoomEnabled,
                )
            }
        }
    }
}

@Composable
fun TranslationSettingsScreen(viewModel: PreferencesViewModel = hiltViewModel()) {
    val appPrefs by viewModel.appPreferences.collectAsStateWithLifecycle()
    val translationState by viewModel.translationState.collectAsStateWithLifecycle()
    var showAutomaticLanguages by remember { mutableStateOf(false) }
    var showNeverTranslateSites by remember { mutableStateOf(false) }
    var showDownloads by remember { mutableStateOf(false) }

    val supportedLanguages = translationState.supportedLanguages?.fromLanguages.orEmpty()
        .distinctBy { it.code }
        .sortedBy { it.localizedDisplayName ?: it.code }
    val automaticLanguages = translationState.languageSettings.orEmpty()
        .filterValues { it == LanguageSetting.ALWAYS }
        .keys
    val automaticSummary = supportedLanguages
        .filter { it.code in automaticLanguages }
        .joinToString { it.localizedDisplayName ?: it.code }
        .ifBlank { stringResource(R.string.settings_translations_automatic_none) }
    val neverTranslateSites = translationState.neverTranslateSites.orEmpty()
    val downloadedLanguages = translationState.languageModels.orEmpty()
        .count { it.status == ModelState.DOWNLOADED }

    PreferenceScreenScaffold(title = stringResource(R.string.settings_translations_title)) {
        item(key = "trans_toggle") {
            TeakSettingsCard {
                PreferenceToggle(
                    label = R.string.settings_translations_enabled,
                    description = R.string.settings_translations_enabled_summary,
                    value = !appPrefs.translationsDisabled,
                    onValueChange = viewModel::updateTranslationsEnabled,
                )
                if (!appPrefs.translationsDisabled) {
                    PreferenceToggle(
                        label = R.string.settings_translations_offer,
                        value = translationState.offerTranslation ?: true,
                        onValueChange = viewModel::updateTranslationOffer,
                    )
                    PreferenceToggle(
                        label = R.string.settings_translations_data_saver,
                        value = appPrefs.translationsDownloadInDataSaver,
                        onValueChange = viewModel::updateTranslationsDownloadInDataSaver,
                    )
                }
            }
        }

        if (!appPrefs.translationsDisabled) {
            item(key = "trans_prefs") {
                TeakSettingsCard(stringResource(R.string.settings_translations_preferences)) {
                    SettingsNavRow(
                        label = R.string.settings_translations_automatic,
                        description = automaticSummary,
                        onClicked = { showAutomaticLanguages = true },
                    )
                    SettingsNavRow(
                        label = R.string.settings_translations_never_sites,
                        description = if (neverTranslateSites.isEmpty()) {
                            stringResource(R.string.settings_translations_never_sites_none)
                        } else {
                            stringResource(R.string.settings_translations_never_sites_count, neverTranslateSites.size)
                        },
                        onClicked = { showNeverTranslateSites = true },
                    )
                    SettingsNavRow(
                        label = R.string.settings_translations_download_languages,
                        description = stringResource(
                            R.string.settings_translations_downloaded_count,
                            downloadedLanguages,
                        ),
                        onClicked = { showDownloads = true },
                    )
                }
            }
        }
    }

    if (showAutomaticLanguages) {
        AutomaticTranslationDialog(
            languages = supportedLanguages,
            automaticLanguages = automaticLanguages,
            onLanguageChecked = viewModel::updateAutomaticTranslation,
            onDismiss = { showAutomaticLanguages = false },
        )
    }
    if (showNeverTranslateSites) {
        NeverTranslateSitesDialog(
            sites = neverTranslateSites,
            onRemove = viewModel::removeNeverTranslateSite,
            onDismiss = { showNeverTranslateSites = false },
        )
    }
    if (showDownloads) {
        TranslationDownloadsDialog(
            models = translationState.languageModels.orEmpty(),
            onModelChecked = viewModel::manageLanguageModel,
            onDismiss = { showDownloads = false },
        )
    }
}

@Composable
private fun AutomaticTranslationDialog(
    languages: List<Language>,
    automaticLanguages: Set<String>,
    onLanguageChecked: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    AlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        miuixTitle = stringResource(R.string.settings_translations_manage_automatic),
        renderTextContentInMiuix = true,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_translations_manage_automatic_summary),
                    fontSize = 13.5.sp,
                    color = colors.onBackgroundVariant,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    languages.forEach { language ->
                        val checked = language.code in automaticLanguages
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLanguageChecked(language.code, !checked) }
                                .padding(vertical = 8.dp),
                        ) {
                            Checkbox(
                                state = ToggleableState(checked),
                                onClick = { onLanguageChecked(language.code, !checked) },
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = language.localizedDisplayName ?: language.code,
                                fontSize = 15.sp,
                                color = colors.onSurface,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                miuixText = stringResource(R.string.settings_translations_done),
                primary = true,
            ) {}
        },
    )
}

@Composable
private fun NeverTranslateSitesDialog(
    sites: List<String>,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    AlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        miuixTitle = stringResource(R.string.settings_translations_manage_sites),
        renderTextContentInMiuix = true,
        text = {
            if (sites.isEmpty()) {
                Text(
                    text = stringResource(R.string.settings_translations_manage_sites_empty),
                    fontSize = 14.sp,
                    color = colors.onBackgroundVariant,
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    sites.forEach { site ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                        ) {
                            Text(
                                text = site,
                                fontSize = 14.5.sp,
                                color = colors.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = stringResource(R.string.settings_translations_remove),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = HyperDanger,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onRemove(site) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                miuixText = stringResource(R.string.settings_translations_done),
                primary = true,
            ) {}
        },
    )
}

@Composable
private fun TranslationDownloadsDialog(
    models: List<LanguageModel>,
    onModelChecked: (String, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    AlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        miuixTitle = stringResource(R.string.settings_translations_manage_downloads),
        renderTextContentInMiuix = true,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_translations_manage_downloads_summary),
                    fontSize = 13.5.sp,
                    color = colors.onBackgroundVariant,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    models.filter { it.language != null }
                        .sortedBy { it.language?.localizedDisplayName ?: it.language?.code }
                        .forEach { model ->
                            val language = requireNotNull(model.language)
                            val downloading = model.status == ModelState.DOWNLOAD_IN_PROGRESS
                            val downloaded = model.status == ModelState.DOWNLOADED
                            val checked = downloaded || downloading
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !downloading) { onModelChecked(language.code, !checked) }
                                    .padding(vertical = 8.dp),
                            ) {
                                Checkbox(
                                    state = ToggleableState(checked),
                                    enabled = !downloading,
                                    onClick = if (!downloading) {
                                        { onModelChecked(language.code, !checked) }
                                    } else {
                                        null
                                    },
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = language.localizedDisplayName ?: language.code,
                                        fontSize = 15.sp,
                                        color = colors.onSurface,
                                    )
                                    if (downloading || downloaded) {
                                        Text(
                                            text = stringResource(
                                                if (downloading) {
                                                    R.string.settings_translations_model_downloading
                                                } else {
                                                    R.string.settings_translations_model_downloaded
                                                },
                                            ),
                                            fontSize = 12.sp,
                                            color = colors.onBackgroundVariant,
                                        )
                                    }
                                }
                            }
                        }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                miuixText = stringResource(R.string.settings_translations_done),
                primary = true,
            ) {}
        },
    )
}

@Composable
internal fun PreferenceScreenScaffold(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val pageState = rememberTeakPageScrollState()
    val backAction = rememberHyperBackAction(onBack)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    TeakPageScaffold(
        title = title,
        onBack = backAction,
        showBackButton = true,
        pageState = pageState,
        modifier = Modifier.testTag("preferences_screen"),
    ) {
        TeakSettingsPage(
            title = title,
            subtitle = subtitle,
            pageState = pageState,
            contentPadding = PaddingValues(
                start = TeakChromeDefaults.ContentHorizontalPadding,
                end = TeakChromeDefaults.ContentHorizontalPadding,
                top = TeakChromeDefaults.ContentTopPadding,
                bottom = navBottom + TeakChromeDefaults.ContentBottomPadding,
            ),
            content = content,
        )
    }
}

@Composable
internal fun SettingsNavRow(
    @StringRes label: Int,
    description: String? = null,
    @DrawableRes leadingIcon: Int? = null,
    @DrawableRes trailingIcon: Int = R.drawable.icons_chevron_forward,
    onClicked: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    BasicComponent(
        title = stringResource(label),
        summary = description?.takeIf { it.isNotBlank() },
        startAction = leadingIcon?.let { iconRes ->
            { PreferenceLeadingBadge(iconRes) }
        },
        endActions = {
            Icon(
                painter = painterResource(trailingIcon),
                contentDescription = null,
                tint = colors.onSurfaceVariantActions,
                modifier = Modifier.size(18.dp),
            )
        },
        onClick = onClicked,
    )
}

@Composable
private fun passwordSummary(appPrefs: AppPreferences): String {
    return when (resolvePasswordManagerMode(appPrefs.passwordManagerMode)) {
        PasswordManagerMode.PASSWORD_MANAGER_SYSTEM_AUTOFILL ->
            stringResource(R.string.hyperfox_pwd_mode_system_summary)
        else ->
            stringResource(R.string.hyperfox_pwd_mode_builtin_summary)
    }
}

@Composable
private fun autofillSummary(appPrefs: AppPreferences): String {
    return stringResource(
        if (appPrefs.autofillAddressesEnabled || appPrefs.autofillCardsEnabled) {
            R.string.settings_on
        } else {
            R.string.settings_off
        },
    )
}

@Composable
private fun accessibilitySummary(appPrefs: AppPreferences): String {
    return if (appPrefs.accessibilityAutomaticFontSizing) {
        stringResource(R.string.settings_accessibility_auto_font)
    } else {
        stringResource(R.string.settings_accessibility_font_percent, appPrefs.accessibilityFontScale)
    }
}
