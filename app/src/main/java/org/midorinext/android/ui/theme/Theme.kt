package org.midorinext.android.ui.theme

import android.content.Context
import android.os.Build
import android.view.Window
import androidx.annotation.DrawableRes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme as m3DarkColorScheme
import androidx.compose.material3.lightColorScheme as m3LightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.aritxonly.teak.common.settings.hostActivity
import com.aritxonly.teak.common.theme.TeakTheme
import org.midorinext.android.R
import org.midorinext.android.ui.animation.LocalReduceMotion
import org.midorinext.android.ui.animation.systemReduceMotionRequested
import top.yukonga.miuix.kmp.theme.Colors as MiuixColors
import top.yukonga.miuix.kmp.theme.darkColorScheme as miuixDarkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme as miuixLightColorScheme

internal fun Window.enableEdgeToEdgeBeforeAndroid15() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
        WindowCompat.enableEdgeToEdge(this)
    }
}

/** Persisted UI material settings (liquid glass blur & refraction). */
object HyperFoxMaterialPrefs {
    private const val PREFS_NAME = "hyperfox_ui_material_prefs"
    private const val KEY_LIQUID_GLASS = "liquid_glass_enabled"

    @Volatile
    private var loaded = false

    var liquidGlassEnabled by mutableStateOf(true)
        private set

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            liquidGlassEnabled = prefs.getBoolean(KEY_LIQUID_GLASS, true)
            loaded = true
        }
    }

    fun setLiquidGlassEnabled(context: Context, enabled: Boolean) {
        liquidGlassEnabled = enabled
        loaded = true
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_LIQUID_GLASS, enabled)
            .apply()
    }
}

data class MidoriIcons(
    @DrawableRes val zap: Int,
    @DrawableRes val zapAnimated: Int,
)

private val lightIcons = MidoriIcons(
    zap = R.drawable.icons_zap,
    zapAnimated = R.drawable.animated_zap,
)

private val darkAndPrivateIcons = MidoriIcons(
    zap = R.drawable.icons_zap_night,
    zapAnimated = R.drawable.animated_zap_dark,
)

data class MidoriTheme(val dark: Boolean, val private: Boolean, val icons: MidoriIcons)

val LocalMidoriTheme = compositionLocalOf { MidoriTheme(dark = false, private = false, icons = lightIcons) }
val LocalHyperFoxTheme = compositionLocalOf { MidoriTheme(dark = false, private = false, icons = lightIcons) }

fun hyperFoxLightMiuixColors(): MiuixColors = miuixLightColorScheme(
    primary = HyperAccentLight,
    onPrimary = Color.White,
    primaryVariant = HyperAccentVariantLight,
    onPrimaryVariant = Color(0xFF5D1908),
    secondaryVariant = HyperAccentVariantLight,
    onSecondaryVariant = Color.White,
    background = HyperBackgroundLight,
    onBackground = HyperOnBackgroundLight,
    onBackgroundVariant = HyperOnBackgroundVariantLight,
    surface = HyperBackgroundLight,
    onSurface = HyperOnBackgroundLight,
    surfaceVariant = HyperSurfaceVariantLight,
    onSurfaceSecondary = HyperOnBackgroundLight.copy(alpha = 0.8f),
    onSurfaceVariantSummary = HyperOnBackgroundVariantLight,
    disabledOnSurface = HyperOnBackgroundVariantLight.copy(alpha = 0.5f),
    surfaceContainer = HyperSurfaceContainerLight,
    onSurfaceContainer = HyperOnBackgroundLight,
    onSurfaceContainerVariant = HyperOnBackgroundVariantLight,
    surfaceContainerHigh = HyperSurfaceContainerHighLight,
    onSurfaceContainerHigh = HyperOnBackgroundLight,
    surfaceContainerHighest = Color(0xFFE0E0E0),
    onSurfaceContainerHighest = HyperOnBackgroundLight,
    outline = HyperOutlineLight,
    dividerLine = HyperDividerLight,
)

fun hyperFoxDarkMiuixColors(): MiuixColors = miuixDarkColorScheme(
    primary = HyperAccentDark,
    onPrimary = Color(0xFF1F0903),
    primaryVariant = HyperAccentVariantDark,
    onPrimaryVariant = Color(0xFFFFDDD3),
    secondaryVariant = HyperAccentVariantDark,
    onSecondaryVariant = Color.White,
    background = HyperBackgroundDark,
    onBackground = HyperOnBackgroundDark,
    onBackgroundVariant = HyperOnBackgroundVariantDark,
    surface = HyperBackgroundDark,
    onSurface = HyperOnBackgroundDark,
    surfaceVariant = HyperSurfaceVariantDark,
    onSurfaceSecondary = HyperOnBackgroundDark.copy(alpha = 0.82f),
    onSurfaceVariantSummary = HyperOnBackgroundVariantDark,
    disabledOnSurface = HyperOnBackgroundVariantDark.copy(alpha = 0.5f),
    surfaceContainer = HyperSurfaceContainerDark,
    onSurfaceContainer = HyperOnBackgroundDark,
    onSurfaceContainerVariant = HyperOnBackgroundVariantDark,
    surfaceContainerHigh = HyperSurfaceContainerHighDark,
    onSurfaceContainerHigh = HyperOnBackgroundDark,
    surfaceContainerHighest = Color(0xFF303034),
    onSurfaceContainerHighest = HyperOnBackgroundDark,
    outline = HyperOutlineDark,
    dividerLine = HyperDividerDark,
)

fun hyperFoxPrivateMiuixColors(): MiuixColors = miuixDarkColorScheme(
    primary = HyperAccentPrivate,
    onPrimary = Color(0xFF1A0836),
    primaryVariant = HyperAccentVariantPrivate,
    onPrimaryVariant = Color(0xFFEBDCFF),
    secondaryVariant = HyperAccentVariantPrivate,
    onSecondaryVariant = Color.White,
    background = HyperBackgroundPrivate,
    onBackground = HyperOnBackgroundPrivate,
    onBackgroundVariant = HyperOnBackgroundVariantPrivate,
    surface = HyperBackgroundPrivate,
    onSurface = HyperOnBackgroundPrivate,
    surfaceVariant = HyperSurfaceVariantPrivate,
    onSurfaceSecondary = HyperOnBackgroundPrivate.copy(alpha = 0.84f),
    onSurfaceVariantSummary = HyperOnBackgroundVariantPrivate,
    disabledOnSurface = HyperOnBackgroundVariantPrivate.copy(alpha = 0.5f),
    surfaceContainer = HyperSurfaceContainerPrivate,
    onSurfaceContainer = HyperOnBackgroundPrivate,
    onSurfaceContainerVariant = HyperOnBackgroundVariantPrivate,
    surfaceContainerHigh = HyperSurfaceContainerHighPrivate,
    onSurfaceContainerHigh = HyperOnBackgroundPrivate,
    surfaceContainerHighest = Color(0xFF332652),
    onSurfaceContainerHighest = HyperOnBackgroundPrivate,
    outline = HyperOutlinePrivate,
    dividerLine = HyperDividerPrivate,
)

val lightColorScheme: ColorScheme = m3LightColorScheme(
    primary = HyperAccentLight,
    onPrimary = Color.White,
    primaryContainer = HyperAccentContainerLight,
    onPrimaryContainer = HyperOnBackgroundLight,
    inversePrimary = HyperAccentDark,
    secondary = HyperOnBackgroundVariantLight,
    onSecondary = Color.White,
    secondaryContainer = HyperAccentContainerLight,
    onSecondaryContainer = HyperOnBackgroundLight,
    tertiary = HyperAccentVariantLight,
    onTertiary = Color.White,
    tertiaryContainer = HyperSurfaceContainerLight,
    onTertiaryContainer = HyperOnBackgroundLight,
    background = HyperBackgroundLight,
    onBackground = HyperOnBackgroundLight,
    surface = HyperSurfaceContainerLight,
    onSurface = HyperOnBackgroundLight,
    surfaceVariant = HyperSurfaceVariantLight,
    onSurfaceVariant = HyperOnBackgroundVariantLight,
    surfaceTint = Color.Transparent,
    inverseSurface = HyperSurfaceContainerHighDark,
    inverseOnSurface = HyperOnBackgroundDark,
    error = ErrorLight,
    onError = Color.White,
    errorContainer = ErrorSurfaceLight,
    onErrorContainer = Color(0xFF410E0B),
    outline = HyperControlOutlineLight,
    outlineVariant = HyperDividerLight,
    scrim = ScrimDark,
    surfaceBright = Color.White,
    surfaceDim = HyperDividerLight,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFAFA),
    surfaceContainer = HyperSurfaceContainerLight,
    surfaceContainerHigh = HyperSurfaceContainerHighLight,
    surfaceContainerHighest = Color(0xFFE4E4E4),
)

val darkColorScheme: ColorScheme = m3DarkColorScheme(
    primary = HyperAccentDark,
    onPrimary = Color(0xFF1F0903),
    primaryContainer = HyperAccentContainerDark,
    onPrimaryContainer = HyperOnBackgroundDark,
    inversePrimary = HyperAccentLight,
    secondary = HyperOnBackgroundVariantDark,
    onSecondary = Color(0xFF141416),
    secondaryContainer = HyperAccentContainerDark,
    onSecondaryContainer = HyperOnBackgroundDark,
    tertiary = HyperAccentDark,
    onTertiary = Color(0xFF1F0903),
    tertiaryContainer = HyperSurfaceContainerHighDark,
    onTertiaryContainer = HyperOnBackgroundDark,
    background = HyperBackgroundDark,
    onBackground = HyperOnBackgroundDark,
    surface = HyperSurfaceContainerDark,
    onSurface = HyperOnBackgroundDark,
    surfaceVariant = HyperSurfaceVariantDark,
    onSurfaceVariant = HyperOnBackgroundVariantDark,
    surfaceTint = Color.Transparent,
    inverseSurface = HyperSurfaceVariantLight,
    inverseOnSurface = HyperOnBackgroundLight,
    error = ErrorDark,
    onError = Color(0xFF450B08),
    errorContainer = ErrorSurfaceDark,
    onErrorContainer = ErrorSurfaceLight,
    outline = HyperControlOutlineDark,
    outlineVariant = HyperDividerDark,
    scrim = ScrimDark,
    surfaceBright = Color(0xFF343438),
    surfaceDim = HyperBackgroundDark,
    surfaceContainerLowest = Color(0xFF0A0A0C),
    surfaceContainerLow = Color(0xFF141416),
    surfaceContainer = HyperSurfaceContainerDark,
    surfaceContainerHigh = HyperSurfaceContainerHighDark,
    surfaceContainerHighest = HyperSurfaceVariantDark,
)

internal val privateColorScheme: ColorScheme = m3DarkColorScheme(
    primary = HyperAccentPrivate,
    onPrimary = Color(0xFF1A0836),
    primaryContainer = HyperAccentContainerPrivate,
    onPrimaryContainer = HyperOnBackgroundPrivate,
    inversePrimary = HyperAccentVariantPrivate,
    secondary = HyperOnBackgroundVariantPrivate,
    onSecondary = HyperBackgroundPrivate,
    secondaryContainer = HyperAccentContainerPrivate,
    onSecondaryContainer = HyperOnBackgroundPrivate,
    tertiary = HyperAccentPrivate,
    onTertiary = Color(0xFF1A0836),
    tertiaryContainer = HyperSurfaceContainerHighPrivate,
    onTertiaryContainer = HyperOnBackgroundPrivate,
    background = HyperBackgroundPrivate,
    onBackground = HyperOnBackgroundPrivate,
    surface = HyperSurfaceContainerPrivate,
    onSurface = HyperOnBackgroundPrivate,
    surfaceVariant = HyperSurfaceVariantPrivate,
    onSurfaceVariant = HyperOnBackgroundVariantPrivate,
    surfaceTint = Color.Transparent,
    inverseSurface = HyperSurfaceVariantLight,
    inverseOnSurface = HyperOnBackgroundLight,
    error = ErrorDark,
    onError = Color(0xFF450B08),
    errorContainer = ErrorSurfaceDark,
    onErrorContainer = ErrorSurfaceLight,
    outline = HyperControlOutlinePrivate,
    outlineVariant = HyperDividerPrivate,
    scrim = ScrimDark,
    surfaceBright = Color(0xFF352857),
    surfaceDim = HyperBackgroundPrivate,
    surfaceContainerLowest = Color(0xFF06040D),
    surfaceContainerLow = Color(0xFF120D1F),
    surfaceContainer = HyperSurfaceContainerPrivate,
    surfaceContainerHigh = HyperSurfaceContainerHighPrivate,
    surfaceContainerHighest = HyperSurfaceVariantPrivate,
)

val HyperFoxShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun HyperFoxTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    privacy: Boolean = false,
    blurEnabled: Boolean? = null,
    updateSystemBars: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    if (!view.isInEditMode) {
        HyperFoxMaterialPrefs.ensureLoaded(context)
    }
    val reduceMotion = if (view.isInEditMode) false else systemReduceMotionRequested()
    val effectiveDark = darkTheme || privacy
    val effectiveBlur = blurEnabled ?: HyperFoxMaterialPrefs.liquidGlassEnabled
    val icons = if (effectiveDark) darkAndPrivateIcons else lightIcons
    val themeState = MidoriTheme(dark = darkTheme, private = privacy, icons = icons)

    val lightMiuix = hyperFoxLightMiuixColors()
    val darkMiuix = if (privacy) hyperFoxPrivateMiuixColors() else hyperFoxDarkMiuixColors()
    val materialColors = when {
        privacy -> privateColorScheme
        darkTheme -> darkColorScheme
        else -> lightColorScheme
    }

    // Provide theme/motion locals OUTSIDE TeakTheme so root-hosted modals/bottom sheets inside
    // TeakModalHost inherit the same values as page content.
    CompositionLocalProvider(
        LocalMidoriTheme provides themeState,
        LocalHyperFoxTheme provides themeState,
        LocalReduceMotion provides reduceMotion,
    ) {
        TeakTheme(
            dark = effectiveDark,
            lightColors = lightMiuix,
            darkColors = darkMiuix,
            materialColors = materialColors,
            blurEnabled = effectiveBlur,
            refractionEnabled = effectiveBlur,
        ) {
            if (updateSystemBars && !view.isInEditMode) {
                SyncSystemBars(lightIcons = !effectiveDark)
            }
            content()
        }
    }
}

@Composable
private fun SyncSystemBars(lightIcons: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, lightIcons) {
        view.context.hostActivity()?.window?.let { window ->
            WindowCompat.getInsetsController(window, window.decorView).apply {
                isAppearanceLightStatusBars = lightIcons
                isAppearanceLightNavigationBars = lightIcons
            }
        }
        onDispose { }
    }
}

/** Compatibility alias delegating directly to [HyperFoxTheme]. */
@Composable
fun MidoriBrowserTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    privacy: Boolean = false,
    updateSystemBars: Boolean = true,
    content: @Composable () -> Unit,
) {
    HyperFoxTheme(
        darkTheme = darkTheme,
        privacy = privacy,
        updateSystemBars = updateSystemBars,
        content = content,
    )
}
