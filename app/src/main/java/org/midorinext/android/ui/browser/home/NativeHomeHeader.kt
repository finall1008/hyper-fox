package org.midorinext.android.ui.browser.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aritxonly.teak.common.material.LocalTeakMaterialSpec
import com.aritxonly.teak.common.material.TeakGlassIconButton
import com.aritxonly.teak.common.material.TeakGlassRecipes
import com.aritxonly.teak.common.material.TeakGlassSurface
import com.aritxonly.teak.common.material.teakGlassControlShadow
import com.aritxonly.teak.common.theme.TeakUiStyle
import com.kyant.shapes.Capsule
import org.midorinext.android.R
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun NativeHomeHeader(
    private: Boolean,
    onSwitchBrowsingMode: () -> Unit,
    modifier: Modifier = Modifier,
    showLogo: Boolean = true,
    onCustomize: (() -> Unit)? = null,
    wallpaper: Boolean = false,
    wallpaperTint: Color = Color.White,
    wallpaperDark: Boolean = true,
    wallpaperShadow: Shadow? = null,
    glassBackdrop: Backdrop? = null,
    onSearch: (() -> Unit)? = null,
) {
    val colors = MiuixTheme.colorScheme
    val materialSpec = LocalTeakMaterialSpec.current
    val useGlass = wallpaper && !TeakUiStyle.isClassic
    val activeGlassBackdrop = if (useGlass && materialSpec.textureBlurEnabled) glassBackdrop else null
    val controlGlassTint = remember(wallpaperDark, activeGlassBackdrop != null, materialSpec.fineTuning) {
        homeControlGlassTint(
            isDark = wallpaperDark,
            blurEnabled = activeGlassBackdrop != null,
            fineTuning = materialSpec.fineTuning,
        )
    }
    val titleColor = if (wallpaper) wallpaperTint else colors.onBackground
    val actionTint = if (wallpaper) wallpaperTint else colors.onSurface
    val actionBg = if (wallpaper) controlGlassTint else colors.surfaceContainer

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (showLogo) {
                Row(
                    modifier = Modifier
                        .semantics(mergeDescendants = true) {}
                        .testTag("native_home_brand"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stringResource(R.string.hyperfox_b_brand_name),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = titleColor,
                        letterSpacing = (-0.5).sp,
                        style = LocalTextStyle.current.copy(shadow = wallpaperShadow),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (private) {
                        Box(
                            modifier = Modifier
                                .clip(Capsule())
                                .background(colors.primary.copy(alpha = 0.18f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.hyperfox_b_home_private_badge),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.primary,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            if (onCustomize != null) {
                // Sample only the dedicated static wallpaper backdrop (sibling to LazyColumn);
                // pass null when no wallpaper is active so it never samples the outer page backdrop.
                TeakGlassIconButton(
                    onClick = onCustomize,
                    size = 42.dp,
                    tint = actionBg,
                    backdrop = activeGlassBackdrop,
                    baseAlpha = if (wallpaper) 0f else 1f,
                    isDarkOverride = if (wallpaper) wallpaperDark else null,
                    modifier = Modifier.testTag("native_home_customize"),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.icons_edit),
                        contentDescription = stringResource(R.string.menu_customize_homepage),
                        tint = actionTint,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            TeakGlassIconButton(
                onClick = onSwitchBrowsingMode,
                size = 42.dp,
                tint = if (private) colors.primary.copy(alpha = 0.22f) else actionBg,
                backdrop = activeGlassBackdrop,
                baseAlpha = if (wallpaper && !private) 0f else 1f,
                isDarkOverride = if (wallpaper && !private) wallpaperDark else null,
                modifier = Modifier.testTag(if (private) "native_home_normal" else "native_home_private"),
            ) {
                Icon(
                    painter = painterResource(
                        if (private) R.drawable.icons_tab_smiley else R.drawable.icons_privacy_mask,
                    ),
                    contentDescription = stringResource(if (private) R.string.home_normal else R.string.home_private),
                    tint = if (private) colors.primary else actionTint,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        if (onSearch != null) {
            val capsuleShape = Capsule()
            if (useGlass) {
                val searchRecipe = remember(materialSpec.fineTuning) {
                    TeakGlassRecipes.floatingNavigation(materialSpec.fineTuning)
                }
                val searchInteractions = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .homePressFeedback(searchInteractions)
                        .teakGlassControlShadow(
                            shape = capsuleShape,
                            isDarkOverride = wallpaperDark,
                        ),
                ) {
                    TeakGlassSurface(
                        modifier = Modifier.fillMaxSize(),
                        shape = capsuleShape,
                        recipe = searchRecipe,
                        tint = controlGlassTint,
                        baseAlpha = 0f,
                        backdrop = activeGlassBackdrop,
                        contentAlignment = Alignment.CenterStart,
                        flatBackgroundColor = colors.surfaceContainer,
                        isDarkOverride = wallpaperDark,
                    ) {
                        HomeSoftGlowSheen(isDark = wallpaperDark)
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .clickable(
                                    interactionSource = searchInteractions,
                                    indication = ripple(),
                                    role = Role.Button,
                                    onClick = onSearch,
                                )
                                .padding(horizontal = 18.dp)
                                .testTag("native_home_search_capsule"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.icons_search),
                                contentDescription = null,
                                tint = wallpaperTint.copy(alpha = 0.78f),
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = stringResource(R.string.hyperfox_b_home_search_hint),
                                fontSize = 15.5.sp,
                                color = wallpaperTint.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            } else {
                val searchBg = if (wallpaper) {
                    (if (wallpaperDark) Color(0xFF1C1C1E) else Color.White).copy(alpha = 0.76f)
                } else {
                    colors.surfaceContainer
                }
                val searchBorder = if (wallpaper) {
                    BorderStroke(0.6.dp, wallpaperTint.copy(alpha = 0.16f))
                } else {
                    BorderStroke(0.5.dp, colors.dividerLine)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .clip(capsuleShape)
                        .background(searchBg)
                        .border(searchBorder, capsuleShape)
                        .clickable(role = Role.Button, onClick = onSearch)
                        .padding(horizontal = 18.dp)
                        .testTag("native_home_search_capsule"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.icons_search),
                        contentDescription = null,
                        tint = if (wallpaper) wallpaperTint.copy(alpha = 0.78f) else colors.onSurfaceVariantSummary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.hyperfox_b_home_search_hint),
                        fontSize = 15.5.sp,
                        color = if (wallpaper) wallpaperTint.copy(alpha = 0.78f) else colors.onSurfaceVariantSummary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
