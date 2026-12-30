package org.midorinext.android.ui.browser.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import com.kyant.shapes.Capsule
import org.midorinext.android.R
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val PrivateCardShape = TeakContinuousCornerShape(22.dp)

@Composable
fun HomePrivateBrowsing(
    onSwitchBrowsingMode: () -> Unit,
    modifier: Modifier = Modifier,
    extraBottomPadding: Dp = 0.dp,
) {
    val focusManager = LocalFocusManager.current
    val colors = MiuixTheme.colorScheme

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.background)
            .testTag("native_private_home")
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) {
                focusManager.clearFocus()
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp + extraBottomPadding),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            NativeHomeHeader(
                private = true,
                onSwitchBrowsingMode = onSwitchBrowsingMode,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(PrivateCardShape)
                    .background(colors.surfaceContainer)
                    .border(
                        BorderStroke(0.8.dp, colors.primary.copy(alpha = 0.28f)),
                        PrivateCardShape,
                    )
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                HomePrivateBrowsingContent(
                    iconColor = colors.primary,
                )

                MiuixButton(
                    onClick = onSwitchBrowsingMode,
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 26.dp,
                    colors = MiuixButtonDefaults.buttonColors(
                        color = colors.primary.copy(alpha = 0.18f),
                        contentColor = colors.primary,
                    ),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.icons_tab_smiley),
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.hyperfox_b_home_private_switch_normal),
                        color = colors.primary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }
}

@Composable
fun HomePrivateBrowsingContent(
    modifier: Modifier = Modifier,
    iconColor: Color = MiuixTheme.colorScheme.primary,
    iconScale: Float = 1f,
    iconPaddingBottom: Dp = 14.dp,
    titleFontSize: TextUnit = 22.sp,
    titleLineHeight: TextUnit = 28.sp,
    textFontSize: TextUnit = 14.sp,
    textLineHeight: TextUnit = 21.sp,
) {
    val colors = MiuixTheme.colorScheme
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(
            modifier = Modifier
                .padding(bottom = iconPaddingBottom)
                .size(64.dp * iconScale)
                .clip(CircleShape)
                .background(iconColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.icons_privacy_mask_small),
                contentDescription = null,
                colorFilter = ColorFilter.tint(color = iconColor),
                modifier = Modifier.size(width = 36.dp * iconScale, height = 42.dp * iconScale),
            )
        }
        Box(
            modifier = Modifier
                .clip(Capsule())
                .background(iconColor.copy(alpha = 0.16f))
                .padding(horizontal = 10.dp, vertical = 4.dp),
        ) {
            Text(
                text = stringResource(R.string.hyperfox_b_home_private_badge),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = iconColor,
            )
        }
        Text(
            text = stringResource(id = R.string.hyperfox_b_home_private_title),
            fontSize = titleFontSize,
            lineHeight = titleLineHeight,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface,
        )
        Text(
            text = stringResource(id = R.string.hyperfox_b_home_private_desc),
            color = colors.onSurfaceVariantSummary,
            fontSize = textFontSize,
            lineHeight = textLineHeight,
        )
        Spacer(Modifier.height(2.dp))
    }
}
