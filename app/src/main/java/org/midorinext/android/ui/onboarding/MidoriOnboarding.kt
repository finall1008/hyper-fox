package org.midorinext.android.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import com.kyant.shapes.Capsule
import org.midorinext.android.R
import org.midorinext.android.adblock.BlockingLevel
import org.midorinext.android.preferences.app.SearchEnginePreference
import org.midorinext.android.preferences.app.ToolbarPosition
import org.midorinext.android.ui.animation.reduceMotionRequested
import org.midorinext.android.ui.preferences.searchEngineName
import org.midorinext.android.ui.widgets.SearchEngineIcon
import org.midorinext.android.usecases.SearchEngineOption
import org.midorinext.android.usecases.SearchEngines
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val OnboardingCardShape = TeakContinuousCornerShape(22.dp)
private val OnboardingInnerShape = TeakContinuousCornerShape(16.dp)

@Composable
fun MidoriOnboarding(
    toolbarPosition: ToolbarPosition,
    onToolbarPositionSelected: (ToolbarPosition) -> Unit,
    blockingLevel: BlockingLevel,
    onBlockingLevelSelected: (BlockingLevel) -> Unit,
    searchEngine: SearchEnginePreference,
    onSearchEngineSelected: (SearchEnginePreference) -> Unit,
    onComplete: () -> Unit,
) {
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    val totalSteps = 2
    val toolbarAtBottom = toolbarPosition == ToolbarPosition.BOTTOM
    val reduceMotion = reduceMotionRequested()
    val layoutDirection = LocalLayoutDirection.current
    val colors = MiuixTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        OnboardingTopHeader(
            stepIndex = stepIndex,
            totalSteps = totalSteps,
            onSkip = onComplete,
        )

        AnimatedContent(
            targetState = stepIndex,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            transitionSpec = {
                if (reduceMotion) {
                    fadeIn(tween(140)) togetherWith fadeOut(tween(140))
                } else {
                    val direction = if (targetState >= initialState) 1 else -1
                    val rtlFactor = if (layoutDirection == LayoutDirection.Ltr) 1 else -1
                    val slideDir = direction * rtlFactor
                    (slideInHorizontally(tween(260)) { it * slideDir / 6 } + fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally(tween(180)) { -it * slideDir / 8 } + fadeOut(tween(140)))
                }
            },
            label = "hyperfox_onboarding_step",
        ) { currentStep ->
            if (currentStep == 0) {
                WelcomeAndToolbarStep(
                    toolbarAtBottom = toolbarAtBottom,
                    onToolbarPositionSelected = { selectedBottom ->
                        onToolbarPositionSelected(
                            if (selectedBottom) ToolbarPosition.BOTTOM else ToolbarPosition.TOP,
                        )
                    },
                )
            } else {
                SearchAndProtectionStep(
                    searchEngine = searchEngine,
                    onSearchEngineSelected = onSearchEngineSelected,
                    blockingLevel = blockingLevel,
                    onBlockingLevelSelected = onBlockingLevelSelected,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (stepIndex > 0) {
                MiuixButton(
                    onClick = { stepIndex = 0 },
                    modifier = Modifier
                        .weight(0.38f)
                        .heightIn(min = 52.dp),
                    colors = MiuixButtonDefaults.buttonColors(
                        color = colors.surfaceContainer,
                        contentColor = colors.onSurface,
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.nav_back),
                        color = colors.onSurface,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            MiuixButton(
                onClick = {
                    if (stepIndex == 0) stepIndex = 1 else onComplete()
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .testTag("onboarding_primary"),
                colors = MiuixButtonDefaults.buttonColorsPrimary(
                    color = colors.primary,
                    contentColor = colors.onPrimary,
                ),
            ) {
                Text(
                    text = stringResource(
                        if (stepIndex == 0) R.string.hyperfox_b_onboarding_next
                        else R.string.hyperfox_b_onboarding_start,
                    ),
                    color = colors.onPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun OnboardingTopHeader(
    stepIndex: Int,
    totalSteps: Int,
    onSkip: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val progressDesc = stringResource(R.string.hyperfox_b_onboarding_step, stepIndex + 1, totalSteps)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .semantics { contentDescription = progressDesc },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            repeat(totalSteps) { index ->
                val active = index <= stepIndex
                Box(
                    modifier = Modifier
                        .weight(if (index == stepIndex) 1.5f else 1f)
                        .height(5.dp)
                        .clip(Capsule())
                        .background(if (active) colors.primary else colors.dividerLine),
                )
            }
        }

        Box(
            modifier = Modifier
                .clip(Capsule())
                .clickable(role = Role.Button, onClick = onSkip)
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("onboarding_skip"),
        ) {
            Text(
                text = stringResource(R.string.hyperfox_b_onboarding_skip),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = colors.onBackgroundVariant,
            )
        }
    }
}

@Composable
private fun WelcomeAndToolbarStep(
    toolbarAtBottom: Boolean,
    onToolbarPositionSelected: (Boolean) -> Unit,
) {
    val colors = MiuixTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 24.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(TeakContinuousCornerShape(18.dp))
                    .background(colors.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(R.mipmap.ic_launcher_foreground),
                    contentDescription = stringResource(R.string.hyperfox_b_brand_name),
                    modifier = Modifier.size(48.dp),
                )
            }
            Text(
                text = stringResource(R.string.hyperfox_b_onboarding_welcome_title),
                fontSize = 30.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onBackground,
            )
            Text(
                text = stringResource(R.string.hyperfox_b_onboarding_welcome_subtitle),
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = colors.onBackgroundVariant,
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.hyperfox_b_onboarding_toolbar_section),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onBackgroundVariant,
                modifier = Modifier.padding(start = 6.dp),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ToolbarPlacementCard(
                    title = stringResource(R.string.onboarding_toolbar_bottom),
                    subtitle = stringResource(R.string.hyperfox_b_onboarding_toolbar_bottom_desc),
                    toolbarAtBottom = true,
                    selected = toolbarAtBottom,
                    onClick = { onToolbarPositionSelected(true) },
                    modifier = Modifier.weight(1f),
                )
                ToolbarPlacementCard(
                    title = stringResource(R.string.onboarding_toolbar_top),
                    subtitle = stringResource(R.string.hyperfox_b_onboarding_toolbar_top_desc),
                    toolbarAtBottom = false,
                    selected = !toolbarAtBottom,
                    onClick = { onToolbarPositionSelected(false) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ToolbarPlacementCard(
    title: String,
    subtitle: String,
    toolbarAtBottom: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = modifier
            .clip(OnboardingCardShape)
            .background(colors.surfaceContainer)
            .border(
                BorderStroke(
                    width = if (selected) 2.dp else 0.8.dp,
                    color = if (selected) colors.primary else colors.dividerLine,
                ),
                OnboardingCardShape,
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
                .clip(OnboardingInnerShape)
                .background(colors.background)
                .border(0.6.dp, colors.dividerLine, OnboardingInnerShape)
                .padding(10.dp),
        ) {
            // Subtle simulated webpage content lines
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(0.72f)
                        .height(8.dp)
                        .clip(Capsule())
                        .background(colors.surfaceVariant),
                )
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(Capsule())
                        .background(colors.surfaceVariant.copy(alpha = 0.7f)),
                )
                Box(
                    Modifier
                        .fillMaxWidth(0.55f)
                        .height(8.dp)
                        .clip(Capsule())
                        .background(colors.surfaceVariant.copy(alpha = 0.5f)),
                )
            }

            // Floating liquid-glass address capsule mockup
            Row(
                modifier = Modifier
                    .align(if (toolbarAtBottom) Alignment.BottomCenter else Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(26.dp)
                    .clip(Capsule())
                    .background(
                        if (selected) colors.primary.copy(alpha = 0.16f) else colors.surfaceContainerHigh,
                    )
                    .border(
                        0.8.dp,
                        if (selected) colors.primary else colors.dividerLine,
                        Capsule(),
                    )
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (selected) colors.primary else colors.onSurfaceVariantSummary),
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(Capsule())
                        .background(colors.onSurface.copy(alpha = 0.18f)),
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) colors.primary else colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = colors.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SearchAndProtectionStep(
    searchEngine: SearchEnginePreference,
    onSearchEngineSelected: (SearchEnginePreference) -> Unit,
    blockingLevel: BlockingLevel,
    onBlockingLevelSelected: (BlockingLevel) -> Unit,
) {
    val colors = MiuixTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 20.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.hyperfox_b_onboarding_setup_title),
                fontSize = 28.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onBackground,
            )
            Text(
                text = stringResource(R.string.hyperfox_b_onboarding_setup_subtitle),
                fontSize = 14.5.sp,
                lineHeight = 21.sp,
                color = colors.onBackgroundVariant,
            )
        }

        // Default search engine 22dp card
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.hyperfox_b_onboarding_search_section),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onBackgroundVariant,
                modifier = Modifier.padding(start = 6.dp),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(OnboardingCardShape)
                    .background(colors.surfaceContainer)
                    .selectableGroup(),
            ) {
                SearchEngines.builtInEngines.forEachIndexed { index, engine ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                            color = colors.dividerLine,
                        )
                    }
                    val isSelected = searchEngine == engine
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { onSearchEngineSelected(engine) },
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        SearchEngineIcon(
                            option = SearchEngineOption(SearchEngines.id(engine), engine.name, engine),
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            text = searchEngineName(engine),
                            fontSize = 15.5.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) colors.primary else colors.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        SelectionCheckDot(selected = isSelected)
                    }
                }
            }
        }

        // Tracking & ad protection 22dp card
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.hyperfox_b_onboarding_protection_section),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onBackgroundVariant,
                modifier = Modifier.padding(start = 6.dp),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(OnboardingCardShape)
                    .background(colors.surfaceContainer)
                    .selectableGroup(),
            ) {
                BlockingLevel.entries.forEachIndexed { index, option ->
                    if (index > 0) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.5.dp,
                            color = colors.dividerLine,
                        )
                    }
                    val isSelected = blockingLevel == option
                    val labelRes = when (option) {
                        BlockingLevel.OFF -> R.string.adblock_level_off
                        BlockingLevel.TRACKERS -> R.string.adblock_level_trackers
                        BlockingLevel.TRACKERS_AND_ADS -> R.string.adblock_level_trackers_ads
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { onBlockingLevelSelected(option) },
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            fontSize = 15.5.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) colors.primary else colors.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        SelectionCheckDot(selected = isSelected)
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectionCheckDot(selected: Boolean) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(if (selected) colors.primary else Color.Transparent)
            .border(
                width = if (selected) 0.dp else 1.5.dp,
                color = if (selected) colors.primary else colors.outline,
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
