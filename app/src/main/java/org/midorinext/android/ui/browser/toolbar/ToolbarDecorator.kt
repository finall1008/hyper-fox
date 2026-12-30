package org.midorinext.android.ui.browser.toolbar

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.shapes.Capsule
import org.midorinext.android.R
import org.midorinext.android.ui.animation.LocalReduceMotion
import org.midorinext.android.ui.animation.MidoriMotion
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ToolbarDecorator(
    state: ToolbarState,
    hintColor: Color,
    innerTextField: @Composable () -> Unit,
    trailingIcons: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    leadingContent: (@Composable () -> Unit)? = null,
    onMidoriIconClicked: () -> Unit = {},
    fieldHeight: Dp = AddressBarHeight,
    useGlassBackground: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    val fieldColor by animateColorAsState(
        targetValue = if (useGlassBackground) {
            Color.Transparent
        } else if (state.hasFocus) {
            colors.surfaceContainerHigh
        } else {
            colors.surfaceContainer
        },
        animationSpec = if (LocalReduceMotion.current) snap() else tween(MidoriMotion.FeedbackDurationMillis),
        label = "address field focus",
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .height(fieldHeight)
            .clip(Capsule())
            .background(fieldColor),
    ) {
        if (leadingContent != null) {
            leadingContent()
        } else {
            when (state) {
                is BrowserToolbarState -> {
                    val shouldShowSearchIcon = state.hasFocus || state.onMidori || state.text.text.isEmpty()
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .fillMaxHeight()
                            .padding(start = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (shouldShowSearchIcon) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .clickable { onMidoriIconClicked() },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.icons_search),
                                    contentDescription = null,
                                    tint = colors.onSurfaceVariantSummary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        } else {
                            SiteSecurityIcon(state)
                        }
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .padding(start = 10.dp)
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable { onMidoriIconClicked() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.icons_search),
                            contentDescription = null,
                            tint = colors.onSurfaceVariantSummary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(2f)
                .padding(start = 6.dp, end = 6.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (state.text.text.isEmpty()) {
                Text(
                    text = when (state) {
                        is BrowserToolbarState -> {
                            val currentUrl by state.currentUrl.collectAsStateWithLifecycle()
                            if (!state.onMidori && currentUrl?.isNotBlank() == true &&
                                currentUrl?.startsWith("http://") == false &&
                                currentUrl?.startsWith("https://") == false &&
                                currentUrl?.startsWith("moz-extension://") == false
                            ) {
                                currentUrl ?: ""
                            } else {
                                stringResource(
                                    if (state.hasFocus) R.string.browser_toolbar_hint
                                    else R.string.hyperfox_b_home_search_hint,
                                )
                            }
                        }
                        else -> stringResource(id = R.string.browser_toolbar_hint)
                    },
                    fontSize = 15.sp,
                    color = hintColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            innerTextField()
        }

        trailingIcons()
    }
}
