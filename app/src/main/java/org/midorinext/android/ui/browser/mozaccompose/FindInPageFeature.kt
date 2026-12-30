package org.midorinext.android.ui.browser.mozaccompose

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.material.TeakGlassSurface
import com.aritxonly.teak.common.material.teakGlassControlShadow
import com.kyant.shapes.Capsule
import mozilla.components.browser.state.selector.selectedTab
import mozilla.components.browser.state.store.BrowserStore
import mozilla.components.concept.engine.EngineView
import mozilla.components.lib.state.ext.observeAsComposableState
import org.midorinext.android.R
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Set to true inside the backdrop-recorded EngineView subtree when [BrowserScreen] hosts
 * [FindInPageFeature] outside the layerBackdrop so the floating glass capsule can sample
 * the live webpage without recursive GPU backdrop sampling.
 */
internal val LocalFindInPageHostedExternally = compositionLocalOf { false }

@Composable
fun FindInPageFeature(
    engineView: EngineView,
    store: BrowserStore,
    enabled: () -> Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (LocalFindInPageHostedExternally.current) return

    val session by store.observeAsComposableState { state ->
        state.selectedTab?.engineState?.engineSession
    }
    val findResultState by store.observeAsComposableState { state ->
        state.selectedTab?.content?.findResults?.lastOrNull()
    }

    var searchText by remember { mutableStateOf("") }
    val dismiss: () -> Unit = {
        onDismiss()
        searchText = ""
        session?.clearFindMatches()
    }

    val isEnabled = enabled()
    BackHandler(isEnabled) {
        dismiss()
    }

    AnimatedVisibility(
        visible = isEnabled,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier,
    ) {
        val focusRequester = remember { FocusRequester() }
        val colors = MiuixTheme.colorScheme
        val capsuleShape = Capsule()

        LaunchedEffect(Unit) {
            focusRequester.requestFocus()
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .teakGlassControlShadow(capsuleShape),
            ) {
                TeakGlassSurface(
                    modifier = Modifier.fillMaxSize(),
                    shape = capsuleShape,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 16.dp, end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.icons_search),
                            contentDescription = null,
                            tint = colors.onSurfaceVariantSummary,
                            modifier = Modifier.size(18.dp),
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (searchText.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.hyperfox_b_find_placeholder),
                                    color = colors.onSurfaceVariantSummary,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = searchText,
                                onValueChange = { s: String ->
                                    searchText = s
                                    if (s.isEmpty()) {
                                        session?.clearFindMatches()
                                    } else {
                                        session?.findAll(s)
                                    }
                                },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = colors.onSurface,
                                    fontSize = 15.sp,
                                ),
                                cursorBrush = SolidColor(colors.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester),
                            )
                        }

                        findResultState?.takeIf { searchText.isNotEmpty() }?.let { result ->
                            val ordinal = if (result.numberOfMatches > 0) {
                                result.activeMatchOrdinal + 1
                            } else {
                                result.activeMatchOrdinal
                            }
                            Box(
                                modifier = Modifier
                                    .clip(Capsule())
                                    .background(colors.onSurface.copy(alpha = 0.08f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                            ) {
                                Text(
                                    text = "$ordinal/${result.numberOfMatches}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.onSurfaceVariantSummary,
                                )
                            }

                            FindCapsuleAction(
                                icon = R.drawable.icons_arrow_up,
                                contentDescription = stringResource(R.string.hyperfox_b_find_previous),
                                onClick = { session?.findNext(forward = false) },
                            )
                            FindCapsuleAction(
                                icon = R.drawable.icons_arrow_down,
                                contentDescription = stringResource(R.string.hyperfox_b_find_next),
                                onClick = { session?.findNext(forward = true) },
                            )
                        }

                        FindCapsuleAction(
                            icon = R.drawable.icons_close,
                            contentDescription = stringResource(R.string.hyperfox_b_find_close),
                            onClick = dismiss,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FindCapsuleAction(
    icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(id = icon),
            contentDescription = contentDescription,
            tint = colors.onSurface,
            modifier = Modifier.size(18.dp),
        )
    }
}
