package org.midorinext.android.ui.browser.toolbar

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import com.aritxonly.teak.common.modal.AlertDialog as TeakAlertDialog
import com.aritxonly.teak.common.modal.TextButton as TeakTextButton
import org.midorinext.android.R
import org.midorinext.android.ext.activity
import org.midorinext.android.ext.selectedLocale
import org.midorinext.android.ui.preferences.searchEngineName
import org.midorinext.android.ui.widgets.SearchEngineIcon
import org.midorinext.android.usecases.SearchEngines
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ToolbarInput(
    toolbarState: ToolbarState,
    onCommit: (String) -> Unit,
    modifier: Modifier = Modifier,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    onMidoriIconClicked: () -> Unit = {},
    fieldHeight: Dp = AddressBarHeight,
    useGlassBackground: Boolean = false,
) {
    val miuixColors = MiuixTheme.colorScheme
    val localStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp)
    val mergedStyle = localStyle.merge(TextStyle(color = LocalContentColor.current))

    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val activity = context.activity
    val view = LocalView.current
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val voiceSearchEnabled by toolbarState.voiceSearchEnabled.collectAsStateWithLifecycle()
    var showVoiceUnavailable by remember { mutableStateOf(false) }
    val voiceLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()?.takeIf { it.isNotBlank() }?.let { spoken ->
                    toolbarState.updateTextFromUser(spoken)
                    onCommit(spoken)
                }
        }
    }
    BackHandler(toolbarState.hasFocus) {
        if (ViewCompat.getRootWindowInsets(view)?.isVisible(WindowInsetsCompat.Type.ime()) == true) {
            keyboard?.hide()
        } else {
            toolbarState.updateFocus(false)
            focusManager.clearFocus()
            activity?.forceHideKeyboard()
        }
    }
    var wasEditing by remember { mutableStateOf(false) }
    LaunchedEffect(toolbarState.hasFocus) {
        if (toolbarState.hasFocus) {
            focusRequester.requestFocus()
        } else if (wasEditing) {
            focusManager.clearFocus()
            activity?.forceHideKeyboard()
        }
        wasEditing = toolbarState.hasFocus
    }

    val decorationBox: @Composable (@Composable () -> Unit) -> Unit = { innerTextField ->
        ToolbarDecorator(
            state = toolbarState,
            hintColor = miuixColors.onSurfaceVariantSummary,
            fieldHeight = fieldHeight,
            useGlassBackground = useGlassBackground,
            innerTextField = innerTextField,
            trailingIcons = {
                if (toolbarState.hasFocus) {
                    if (toolbarState.text.text.isNotEmpty()) {
                        IconButton(
                            onClick = { toolbarState.updateTextFromUser("") },
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(
                                painterResource(id = R.drawable.icons_close_circled),
                                contentDescription = "Clear",
                                tint = miuixColors.onSurfaceVariantSummary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    } else if (voiceSearchEnabled) {
                        IconButton(
                            onClick = {
                                try {
                                    voiceLauncher.launch(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, context.selectedLocale().toLanguageTag())
                                    })
                                } catch (_: ActivityNotFoundException) {
                                    showVoiceUnavailable = true
                                }
                            },
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(
                                painterResource(R.drawable.icons_mic),
                                contentDescription = stringResource(R.string.settings_voice_search),
                                tint = miuixColors.onSurfaceVariantSummary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                } else {
                    trailingContent?.invoke()
                }
            },
            leadingContent = leadingContent,
            onMidoriIconClicked = onMidoriIconClicked,
        )
    }

    if (toolbarState.hasFocus) {
        BasicTextField(
            value = toolbarState.text,
            onValueChange = { if (toolbarState.hasFocus) toolbarState.updateTextFromUser(it) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(
                onGo = {
                    onCommit(toolbarState.text.text)
                    toolbarState.updateFocus(false)
                    focusManager.clearFocus()
                    activity?.forceHideKeyboard()
                },
            ),
            singleLine = true,
            textStyle = mergedStyle,
            cursorBrush = SolidColor(miuixColors.primary),
            modifier = modifier.focusRequester(focusRequester),
            decorationBox = decorationBox,
        )
    } else {
        Box(
            modifier = modifier.clickable { toolbarState.updateFocus(true) },
            contentAlignment = Alignment.CenterStart,
        ) {
            decorationBox {
                Text(
                    text = toolbarState.text.text,
                    style = mergedStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }

    TeakAlertDialog(
        show = showVoiceUnavailable,
        onDismissRequest = { showVoiceUnavailable = false },
        miuixTitle = stringResource(R.string.settings_voice_search),
        miuixSummary = stringResource(R.string.settings_voice_search_unavailable),
        confirmButton = {
            TeakTextButton(
                onClick = { showVoiceUnavailable = false },
                miuixText = stringResource(android.R.string.ok),
                primary = true,
                content = {},
            )
        },
    )
}

@Composable
fun KeyboardObserver(
    toolbarState: ToolbarState,
) {
    val activity = LocalContext.current.activity
    DisposableEffect(activity) {
        activity?.registerOnKeyboardHiddenCallback {
            if (toolbarState.hasFocus) {
                toolbarState.updateFocus(false)
            }
        }
        onDispose {
            activity?.unregisterOnKeyboardHiddenCallback()
        }
    }
}

/** Search-engine affordance used by the focused address bar. */
@Composable
fun ToolbarSearchSelector(toolbarState: BrowserToolbarState) {
    val prefs by toolbarState.searchPreferences.collectAsStateWithLifecycle()
    val privateMode by toolbarState.isPrivateMode.collectAsStateWithLifecycle()
    val defaultId = SearchEngines.selectedId(prefs, privateMode)
    val selectedId = toolbarState.searchEngineOverride ?: defaultId
    val options = SearchEngines.options(prefs).filter { option ->
        option.id == selectedId || option.id == defaultId ||
            option.id !in prefs.hiddenSearchEnginesList
    }
    val selected = options.find { it.id == selectedId }
    var expanded by remember { mutableStateOf(false) }
    val selectedName = selected?.let { it.builtIn?.let { builtIn -> searchEngineName(builtIn) } ?: it.name }
    val colors = MiuixTheme.colorScheme

    Box(
        modifier = Modifier
            .padding(start = 6.dp)
            .width(50.dp)
            .height(36.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button) { expanded = true }
            .semantics { selectedName?.let { contentDescription = it } },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            selected?.let { SearchEngineIcon(it, Modifier.size(22.dp)) }
            Spacer(Modifier.width(4.dp))
            Icon(
                painter = painterResource(R.drawable.icons_chevron_down_small),
                contentDescription = null,
                modifier = Modifier.size(8.dp),
                tint = colors.onSurfaceVariantSummary,
            )
        }
        // CRITICAL: keep PopupProperties(focusable = false) so opening the search-engine menu
        // never steals focus from the address bar or triggers KeyboardObserver to exit edit mode.
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            properties = PopupProperties(focusable = false),
            shape = TeakContinuousCornerShape(20.dp),
            containerColor = colors.surfaceContainer,
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = option.builtIn?.let { searchEngineName(it) } ?: option.name,
                            color = if (option.id == selectedId) colors.primary else colors.onSurface,
                        )
                    },
                    leadingIcon = { SearchEngineIcon(option, Modifier.size(22.dp)) },
                    trailingIcon = if (option.id == selectedId) {
                        {
                            Icon(
                                painter = painterResource(R.drawable.icons_check),
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    } else {
                        null
                    },
                    onClick = {
                        toolbarState.searchEngineOverride = option.id
                        expanded = false
                    },
                )
            }
        }
    }
}
