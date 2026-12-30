package org.midorinext.android.ui.preferences

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aritxonly.teak.common.modal.AlertDialog
import com.aritxonly.teak.common.modal.TextButton
import com.aritxonly.teak.common.settings.TeakSettingsCard
import com.aritxonly.teak.common.settings.TeakSettingsSwitchRow
import org.midorinext.android.R
import org.midorinext.android.preferences.app.AppPreferences
import org.midorinext.android.preferences.app.SearchSetting
import org.midorinext.android.ui.nav.NavDestination
import org.midorinext.android.ui.preferences.widgets.PreferenceRow
import org.midorinext.android.ui.theme.HyperDanger
import org.midorinext.android.ui.widgets.SearchEngineIcon
import org.midorinext.android.usecases.SearchEngineOption
import org.midorinext.android.usecases.SearchEngines
import org.midorinext.android.widget.WidgetProvider
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SearchSettingsScreen(
    navigateTo: (NavDestination) -> Unit,
    viewModel: PreferencesViewModel = hiltViewModel(),
) {
    val prefs by viewModel.appPreferences.collectAsStateWithLifecycle()
    PreferenceScreenScaffold(title = stringResource(R.string.settings_search_title)) {
        item(key = "search_engines") {
            TeakSettingsCard(stringResource(R.string.settings_search_engines_group)) {
                SettingsNavRow(
                    label = R.string.settings_default_search_engine,
                    description = selectedEngineName(prefs),
                    leadingIcon = R.drawable.icons_search,
                    onClicked = { navigateTo(NavDestination.DefaultSearchEngineSettings) },
                )
                SettingsNavRow(
                    label = R.string.settings_manage_search_engines,
                    description = stringResource(R.string.settings_manage_search_engines_summary),
                    onClicked = { navigateTo(NavDestination.AlternativeSearchEngineSettings) },
                )
                SearchWidgetRow()
            }
        }

        item(key = "search_suggestions") {
            TeakSettingsCard(stringResource(R.string.settings_search_suggestions_group)) {
                SearchSwitchRow(
                    R.string.settings_show_search_suggestions,
                    !prefs.disableSearchSuggestions,
                ) { viewModel.updateSearchSetting(SearchSetting.SUGGESTIONS, it) }
                SearchCheckboxRow(
                    R.string.settings_search_suggestions_private,
                    prefs.searchSuggestionsInPrivate,
                    enabled = !prefs.disableSearchSuggestions,
                ) { viewModel.updateSearchSetting(SearchSetting.PRIVATE_SUGGESTIONS, it) }
                SearchCheckboxRow(
                    R.string.settings_trending_suggestions,
                    !prefs.disableTrendingSuggestions,
                    enabled = !prefs.disableSearchSuggestions,
                ) { viewModel.updateSearchSetting(SearchSetting.TRENDING, it) }
                SearchSwitchRow(
                    R.string.settings_recent_searches,
                    !prefs.disableRecentSearches,
                ) { viewModel.updateSearchSetting(SearchSetting.RECENT, it) }
            }
        }

        item(key = "search_address_bar") {
            TeakSettingsCard(stringResource(R.string.settings_address_bar_suggest_group)) {
                SearchSwitchRow(R.string.settings_search_history, !prefs.disableHistorySuggestions) {
                    viewModel.updateSearchSetting(SearchSetting.HISTORY, it)
                }
                SearchSwitchRow(R.string.settings_search_bookmarks, !prefs.disableBookmarkSuggestions) {
                    viewModel.updateSearchSetting(SearchSetting.BOOKMARKS, it)
                }
                SearchSwitchRow(R.string.settings_search_open_tabs, !prefs.disableTabSuggestions) {
                    viewModel.updateSearchSetting(SearchSetting.TABS, it)
                }
            }
        }

        item(key = "search_prefs") {
            TeakSettingsCard(stringResource(R.string.settings_address_bar_preferences_group)) {
                SearchSwitchRow(R.string.settings_clipboard_suggestions, !prefs.disableClipboardSuggestions) {
                    viewModel.updateSearchSetting(SearchSetting.CLIPBOARD, it)
                }
                SearchSwitchRow(R.string.settings_voice_search, !prefs.disableVoiceSearch) {
                    viewModel.updateSearchSetting(SearchSetting.VOICE, it)
                }
                SearchSwitchRow(R.string.settings_autocomplete_urls, !prefs.disableUrlAutocomplete) {
                    viewModel.updateSearchSetting(SearchSetting.URL_AUTOCOMPLETE, it)
                }
            }
        }
    }
}

@Composable
fun DefaultSearchEngineSettingsScreen(viewModel: PreferencesViewModel = hiltViewModel()) {
    val prefs by viewModel.appPreferences.collectAsStateWithLifecycle()
    var addEngine by remember { mutableStateOf(false) }
    val options = SearchEngines.options(prefs)

    PreferenceScreenScaffold(title = stringResource(R.string.settings_default_search_engine)) {
        item(key = "normal_engines") {
            TeakSettingsCard(stringResource(R.string.settings_normal_search_engine)) {
                options.forEachIndexed { idx, option ->
                    SearchEngineRadioRow(
                        option = option,
                        selected = SearchEngines.selectedId(prefs) == option.id,
                    ) {
                        if (option.builtIn != null) viewModel.updateSearchEngine(option.builtIn)
                        else viewModel.updateCustomSearchEngine(option.id)
                    }
                    if (idx < options.lastIndex) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
        }

        item(key = "private_engines") {
            TeakSettingsCard(stringResource(R.string.settings_private_search_engine)) {
                SearchRadioRow(
                    label = stringResource(R.string.settings_same_search_engine),
                    selected = !prefs.useSeparatePrivateSearchEngine,
                ) { viewModel.updateSeparatePrivateSearchEngine(false) }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                options.forEachIndexed { idx, option ->
                    SearchEngineRadioRow(
                        option = option,
                        selected = prefs.useSeparatePrivateSearchEngine &&
                            SearchEngines.selectedId(prefs, private = true) == option.id,
                    ) {
                        if (option.builtIn != null) viewModel.updatePrivateSearchEngine(option.builtIn)
                        else viewModel.updateCustomSearchEngine(option.id, private = true)
                    }
                    if (idx < options.lastIndex) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
        }

        item(key = "add_engine") {
            TeakSettingsCard {
                PreferenceRow(
                    label = R.string.settings_add_search_engine,
                    leadingIcon = R.drawable.icons_add_tab,
                    onClicked = { addEngine = true },
                )
            }
        }
    }

    if (addEngine) {
        AddSearchEngineDialog(
            onDismiss = { addEngine = false },
            onAdd = { name, url, suggestions ->
                viewModel.addCustomSearchEngine(name, url, suggestions)
                addEngine = false
            },
        )
    }
}

@Composable
fun AlternativeSearchEngineSettingsScreen(viewModel: PreferencesViewModel = hiltViewModel()) {
    val prefs by viewModel.appPreferences.collectAsStateWithLifecycle()
    var engineToRemove by remember { mutableStateOf<SearchEngineOption?>(null) }
    val options = SearchEngines.options(prefs)
    val colors = MiuixTheme.colorScheme

    PreferenceScreenScaffold(title = stringResource(R.string.settings_manage_search_engines)) {
        item(key = "alt_engines") {
            TeakSettingsCard(stringResource(R.string.settings_alternative_search_engines)) {
                options.forEachIndexed { idx, option ->
                    val isDefault = option.id == SearchEngines.selectedId(prefs) ||
                        (prefs.useSeparatePrivateSearchEngine && option.id == SearchEngines.selectedId(prefs, true))
                    val checked = isDefault || option.id !in prefs.hiddenSearchEnginesList
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isDefault) {
                                viewModel.updateAlternativeSearchEngine(
                                    option.id,
                                    option.id in prefs.hiddenSearchEnginesList,
                                )
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Checkbox(
                            state = ToggleableState(checked),
                            enabled = !isDefault,
                            onClick = if (!isDefault) {
                                { viewModel.updateAlternativeSearchEngine(option.id, !checked) }
                            } else {
                                null
                            },
                        )
                        Spacer(Modifier.width(12.dp))
                        SearchEngineIcon(option, Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = engineName(option),
                            fontSize = 15.5.sp,
                            color = colors.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        if (option.builtIn == null && !isDefault) {
                            IconButton(
                                onClick = { engineToRemove = option },
                                minWidth = 36.dp,
                                minHeight = 36.dp,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.icons_trash),
                                    contentDescription = stringResource(R.string.delete),
                                    tint = HyperDanger,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                    if (idx < options.lastIndex) {
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
        }
    }

    engineToRemove?.let { option ->
        AlertDialog(
            show = true,
            onDismissRequest = { engineToRemove = null },
            miuixTitle = stringResource(R.string.settings_remove_search_engine),
            miuixSummary = option.name,
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.removeCustomSearchEngine(option.id)
                        engineToRemove = null
                    },
                    miuixText = stringResource(R.string.delete),
                    destructive = true,
                ) {}
            },
            dismissButton = {
                TextButton(
                    onClick = { engineToRemove = null },
                    miuixText = stringResource(R.string.download_removal_cancel),
                ) {}
            },
        )
    }
}

@Composable
private fun SearchSwitchRow(label: Int, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    TeakSettingsSwitchRow(
        title = stringResource(label),
        checked = checked,
        onCheckedChange = onCheckedChange,
    )
}

@Composable
private fun SearchCheckboxRow(
    label: Int,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled) { onCheckedChange(!checked) }
            .padding(start = 28.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
    ) {
        Checkbox(
            state = ToggleableState(checked),
            enabled = enabled,
            onClick = if (enabled) {
                { onCheckedChange(!checked) }
            } else {
                null
            },
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(label),
            fontSize = 15.sp,
            color = if (enabled) colors.onSurface else colors.disabledOnSurface,
        )
    }
}

@Composable
private fun SearchEngineRadioRow(option: SearchEngineOption, selected: Boolean, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        SearchEngineIcon(option, Modifier.size(28.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            text = engineName(option),
            fontSize = 15.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) colors.primary else colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(colors.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.icons_check),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun SearchRadioRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Text(
            text = label,
            fontSize = 15.5.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) colors.primary else colors.onSurface,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(colors.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.icons_check),
                    contentDescription = null,
                    tint = colors.primary,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun engineName(option: SearchEngineOption): String =
    option.builtIn?.let { searchEngineName(it) } ?: option.name

@Composable
internal fun selectedEngineName(prefs: AppPreferences): String =
    SearchEngines.options(prefs).find { it.id == SearchEngines.selectedId(prefs) }
        ?.let { engineName(it) } ?: searchEngineName(SearchEngines.defaultEngine)

@Composable
private fun AddSearchEngineDialog(
    onDismiss: () -> Unit,
    onAdd: (String, String, String) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var suggestionUrl by remember { mutableStateOf("") }
    val valid = name.isNotBlank() && SearchEngines.isValidTemplate(url.trim()) &&
        (suggestionUrl.isBlank() || SearchEngines.isValidTemplate(suggestionUrl.trim()))

    AlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        miuixTitle = stringResource(R.string.settings_add_search_engine),
        renderTextContentInMiuix = true,
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(R.string.settings_search_engine_name),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextField(
                    value = url,
                    onValueChange = { url = it },
                    label = stringResource(R.string.settings_search_engine_url),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextField(
                    value = suggestionUrl,
                    onValueChange = { suggestionUrl = it },
                    label = stringResource(R.string.settings_search_suggestion_url),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(R.string.settings_search_engine_url_hint),
                    fontSize = 12.sp,
                    color = colors.onBackgroundVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = valid,
                onClick = { onAdd(name.trim(), url.trim(), suggestionUrl.trim()) },
                miuixText = stringResource(R.string.settings_add_search_engine),
                primary = true,
            ) {}
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                miuixText = stringResource(R.string.download_removal_cancel),
            ) {}
        },
    )
}

@Composable
private fun SearchWidgetRow() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val manager = remember(context) { AppWidgetManager.getInstance(context) }
    val component = remember(context) { ComponentName(context, WidgetProvider::class.java) }
    var installed by remember { mutableStateOf(false) }
    var showHelp by remember { mutableStateOf(false) }
    DisposableEffect(lifecycleOwner, manager, component) {
        val refresh = { installed = manager.getAppWidgetIds(component).isNotEmpty() }
        refresh()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val onClick = {
        if (installed || Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            !manager.isRequestPinAppWidgetSupported
        ) {
            showHelp = true
        } else {
            manager.requestPinAppWidget(component, null, null)
        }
        Unit
    }
    PreferenceRow(
        label = R.string.settings_home_screen_widget,
        trailing = { Switch(checked = installed, onCheckedChange = { onClick() }) },
        onClicked = onClick,
    )
    if (showHelp) {
        AlertDialog(
            show = true,
            onDismissRequest = { showHelp = false },
            miuixTitle = stringResource(R.string.settings_home_screen_widget),
            miuixSummary = stringResource(R.string.settings_widget_instructions),
            confirmButton = {
                TextButton(
                    onClick = { showHelp = false },
                    miuixText = stringResource(android.R.string.ok),
                    primary = true,
                ) {}
            },
        )
    }
}
