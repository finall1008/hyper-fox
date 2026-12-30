package org.midorinext.android.ui.browser.toolbar

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aritxonly.teak.common.chrome.teakProgressiveBarBlur
import com.aritxonly.teak.common.material.TeakGlassPanel
import com.aritxonly.teak.common.material.TeakGlassSurface
import com.aritxonly.teak.common.material.teakGlassControlShadow
import com.kyant.shapes.Capsule
import mozilla.components.browser.icons.BrowserIcons
import org.midorinext.android.preferences.app.AppPreferences
import org.midorinext.android.preferences.app.ToolbarPosition
import org.midorinext.android.suggest.Suggestion
import org.midorinext.android.suggest.SuggestionProvider
import org.midorinext.android.ui.animation.reduceMotionRequested
import org.midorinext.android.ui.browser.shouldShowTabStrip
import org.midorinext.android.ui.browser.suggest.Suggest
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs

internal val ToolbarHeight = 48.dp
internal val AddressBarHeight = 50.dp
private val CompactAddressBarHeight = 44.dp

internal fun AppPreferences.useCompactTabStrip(isTablet: Boolean = false): Boolean =
    shouldShowTabStrip(this, isTablet) && compactTabStrip

internal fun displayToolbarHeight(compact: Boolean) = if (compact) CompactAddressBarHeight else ToolbarHeight

/**
 * HyperOS 4 liquid-glass floating browser toolbar with distinct display and edit states.
 *
 * Display mode floats as a live glass capsule + detached glass action buttons over the web surface.
 * Edit mode opens a full-screen frosted glass suggestion layer with a floating input capsule.
 */
@Composable
fun Toolbar(
    onTextCommit: (String) -> Unit,
    modifier: Modifier = Modifier,
    toolbarState: BrowserToolbarState,
    browserIcons: BrowserIcons,
    beforeTextField: @Composable () -> Unit = {},
    beforeTextFieldVisible: () -> Boolean = { true },
    pageEndAction: @Composable () -> Unit = {},
    pageEndActionVisible: () -> Boolean = { false },
    afterTextField: @Composable () -> Unit = {},
    afterTextFieldVisible: () -> Boolean = { true },
    onMidoriIconClicked: () -> Unit = {},
    onSwipeUp: () -> Unit = {},
    onSwipeDown: () -> Unit = {},
    onSwipeLeft: () -> Unit = {},
    onSwipeRight: () -> Unit = {},
    compact: Boolean = false,
    topStrip: (@Composable () -> Unit)? = null,
) {
    val toolbarPosition by toolbarState.toolbarPosition.collectAsStateWithLifecycle()
    val loadingProgress by toolbarState.loadingProgress.collectAsStateWithLifecycle()
    val suggestions by toolbarState.suggestions.collectAsStateWithLifecycle()
    val recentSearches by toolbarState.recentSearches.collectAsStateWithLifecycle()
    val isEditMode = toolbarState.hasFocus
    val colors = MiuixTheme.colorScheme
    val isDark = MaterialTheme.colorScheme.onSurface.luminance() > 0.5f

    val commitSuggestion: (Suggestion) -> Unit = { suggestion ->
        when (suggestion) {
            is Suggestion.SelectTabSuggestion -> onTextCommit(suggestion.url)
            is Suggestion.SearchSuggestion -> onTextCommit(suggestion.text)
            is Suggestion.BrandSuggestion -> onTextCommit(suggestion.url)
            is Suggestion.OpenTabSuggestion -> (suggestion.url ?: suggestion.title)?.let(onTextCommit)
        }
    }

    if (isEditMode) {
        TeakGlassPanel(
            modifier = modifier.fillMaxSize(),
            shape = RectangleShape,
            baseAlpha = 0.20f,
            solidColor = colors.background,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background.copy(alpha = if (isDark) 0.54f else 0.44f)),
            )
            Column(modifier = Modifier.fillMaxSize()) {
                if (toolbarPosition == ToolbarPosition.BOTTOM) {
                    ToolbarSuggest(
                        toolbarState = toolbarState,
                        toolbarPosition = toolbarPosition,
                        suggestions = suggestions,
                        recentSearches = recentSearches,
                        commitSuggestion = commitSuggestion,
                        commitRecentSearch = onTextCommit,
                        browserIcons = browserIcons,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .statusBarsPadding(),
                    )
                }

                FloatingEditBar(
                    toolbarState = toolbarState,
                    toolbarPosition = toolbarPosition,
                    onTextCommit = onTextCommit,
                    onMidoriIconClicked = onMidoriIconClicked,
                )

                if (toolbarPosition == ToolbarPosition.TOP) {
                    ToolbarSuggest(
                        toolbarState = toolbarState,
                        toolbarPosition = toolbarPosition,
                        suggestions = suggestions,
                        recentSearches = recentSearches,
                        commitSuggestion = commitSuggestion,
                        commitRecentSearch = onTextCommit,
                        browserIcons = browserIcons,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .navigationBarsPadding(),
                    )
                }
            }
        }
    } else {
        FloatingDisplayToolbar(
            modifier = modifier,
            toolbarState = toolbarState,
            toolbarPosition = toolbarPosition,
            loadingProgress = loadingProgress,
            compact = compact,
            beforeTextField = beforeTextField,
            beforeTextFieldVisible = beforeTextFieldVisible,
            pageEndAction = pageEndAction,
            pageEndActionVisible = pageEndActionVisible,
            afterTextField = afterTextField,
            afterTextFieldVisible = afterTextFieldVisible,
            onTextCommit = onTextCommit,
            onMidoriIconClicked = onMidoriIconClicked,
            onSwipeUp = onSwipeUp,
            onSwipeDown = onSwipeDown,
            onSwipeLeft = onSwipeLeft,
            onSwipeRight = onSwipeRight,
            topStrip = topStrip,
        )
    }
}

@Composable
private fun FloatingEditBar(
    toolbarState: BrowserToolbarState,
    toolbarPosition: ToolbarPosition,
    onTextCommit: (String) -> Unit,
    onMidoriIconClicked: () -> Unit,
) {
    val capsuleShape = Capsule()
    val colors = MiuixTheme.colorScheme
    val edgePadding = if (toolbarPosition == ToolbarPosition.BOTTOM) {
        Modifier
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    } else {
        Modifier
            .statusBarsPadding()
            .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 8.dp)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(edgePadding),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(AddressBarHeight)
                .teakGlassControlShadow(capsuleShape),
        ) {
            TeakGlassSurface(
                modifier = Modifier.fillMaxSize(),
                shape = capsuleShape,
            ) {
                CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
                    ToolbarInput(
                        toolbarState = toolbarState,
                        onCommit = onTextCommit,
                        fieldHeight = AddressBarHeight,
                        useGlassBackground = true,
                        modifier = Modifier.fillMaxSize(),
                        leadingContent = { ToolbarSearchSelector(toolbarState) },
                        onMidoriIconClicked = onMidoriIconClicked,
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingDisplayToolbar(
    modifier: Modifier,
    toolbarState: BrowserToolbarState,
    toolbarPosition: ToolbarPosition,
    loadingProgress: Float,
    compact: Boolean,
    beforeTextField: @Composable () -> Unit,
    beforeTextFieldVisible: () -> Boolean,
    pageEndAction: @Composable () -> Unit,
    pageEndActionVisible: () -> Boolean,
    afterTextField: @Composable () -> Unit,
    afterTextFieldVisible: () -> Boolean,
    onTextCommit: (String) -> Unit,
    onMidoriIconClicked: () -> Unit,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit,
    topStrip: (@Composable () -> Unit)?,
) {
    val barHeight = displayToolbarHeight(compact)
    val capsuleShape = Capsule()
    val colors = MiuixTheme.colorScheme
    val reduceMotion = reduceMotionRequested()
    val maxFeedbackPx = with(LocalDensity.current) { 14.dp.toPx() }
    var dragFeedbackPx by remember { mutableFloatStateOf(0f) }
    val animatedDragX by animateFloatAsState(
        targetValue = dragFeedbackPx,
        animationSpec = if (reduceMotion) {
            snap()
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow,
            )
        },
        label = "toolbarSwipeElasticOffset",
    )

    val containerModifier = if (toolbarPosition == ToolbarPosition.TOP) {
        modifier
            .fillMaxWidth()
            .teakProgressiveBarBlur()
            .statusBarsPadding()
            .padding(top = 6.dp, bottom = 6.dp)
    } else {
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(top = 4.dp, bottom = 8.dp)
    }

    Column(modifier = containerModifier) {
        if (topStrip != null) {
            topStrip()
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .height(barHeight),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer { translationX = animatedDragX }
                        .teakGlassControlShadow(capsuleShape)
                        .toolbarGestures(
                            enabled = true,
                            maxFeedbackPx = maxFeedbackPx,
                            onDragFeedback = { dragFeedbackPx = it },
                            onSwipeUp = onSwipeUp,
                            onSwipeDown = onSwipeDown,
                            onSwipeLeft = onSwipeLeft,
                            onSwipeRight = onSwipeRight,
                        ),
                ) {
                    TeakGlassSurface(
                        modifier = Modifier.fillMaxSize(),
                        shape = capsuleShape,
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            ToolbarInput(
                                toolbarState = toolbarState,
                                onCommit = onTextCommit,
                                fieldHeight = barHeight,
                                useGlassBackground = true,
                                modifier = Modifier.fillMaxSize(),
                                leadingContent = if (beforeTextFieldVisible()) beforeTextField else null,
                                trailingContent = if (pageEndActionVisible()) pageEndAction else null,
                                onMidoriIconClicked = onMidoriIconClicked,
                            )

                            ProgressBar(
                                loadingProgress = loadingProgress,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 1.dp)
                                    .height(2.dp),
                            )
                        }
                    }
                }

                if (afterTextFieldVisible()) {
                    afterTextField()
                }
            }
        }
    }
}

private fun Modifier.toolbarGestures(
    enabled: Boolean,
    maxFeedbackPx: Float,
    onDragFeedback: (Float) -> Unit,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit,
): Modifier = if (!enabled) {
    this
} else {
    pointerInput(onSwipeUp, onSwipeDown, onSwipeLeft, onSwipeRight, maxFeedbackPx) {
        var totalDragX = 0f
        var totalDragY = 0f
        detectDragGestures(
            onDragStart = {
                totalDragX = 0f
                totalDragY = 0f
                onDragFeedback(0f)
            },
            onDragCancel = {
                onDragFeedback(0f)
            },
            onDrag = { change, dragAmount ->
                change.consume()
                totalDragX += dragAmount.x
                totalDragY += dragAmount.y
                if (abs(totalDragX) > abs(totalDragY)) {
                    onDragFeedback((totalDragX * 0.28f).coerceIn(-maxFeedbackPx, maxFeedbackPx))
                } else {
                    onDragFeedback(0f)
                }
            },
            onDragEnd = {
                onDragFeedback(0f)
                val threshold = 72.dp.toPx()
                if (abs(totalDragY) > abs(totalDragX)) {
                    when {
                        totalDragY <= -threshold -> onSwipeUp()
                        totalDragY >= threshold -> onSwipeDown()
                    }
                } else {
                    when {
                        totalDragX <= -threshold -> onSwipeLeft()
                        totalDragX >= threshold -> onSwipeRight()
                    }
                }
            },
        )
    }
}

@Composable
private fun ToolbarSuggest(
    toolbarState: BrowserToolbarState,
    toolbarPosition: ToolbarPosition,
    suggestions: Map<SuggestionProvider, List<Suggestion>>,
    recentSearches: List<String>,
    browserIcons: BrowserIcons,
    commitSuggestion: (Suggestion) -> Unit,
    commitRecentSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val showRecentSearches = toolbarState.isQueryPrefilled || toolbarState.text.text.isBlank()
    Box(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { toolbarState.updateFocus(false) },
    ) {
        Suggest(
            suggestions = suggestions,
            onSuggestionClicked = { suggestion ->
                commitSuggestion(suggestion)
                toolbarState.updateFocus(false)
            },
            onSetTextClicked = {
                toolbarState.updateTextFromUser(
                    TextFieldValue(it, selection = TextRange(it.length)),
                )
            },
            toolbarPosition = toolbarPosition,
            browserIcons = browserIcons,
            recentSearches = recentSearches,
            showRecentSearches = showRecentSearches,
            onRecentSearchClicked = { search ->
                commitRecentSearch(search)
                toolbarState.updateFocus(false)
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
