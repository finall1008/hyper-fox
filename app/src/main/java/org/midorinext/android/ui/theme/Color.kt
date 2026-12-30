package org.midorinext.android.ui.theme

import androidx.compose.ui.graphics.Color

// HyperFox HyperOS 4 semantic palette (Light / OLED Dark / Private Dark Purple)
val HyperAccentLight = Color(0xFFD13A0F)
val HyperAccentVariantLight = Color(0xFFB82E08)
val HyperAccentContainerLight = Color(0xFFFFE5DD)
val HyperBackgroundLight = Color(0xFFF3F3F3)
val HyperSurfaceContainerLight = Color(0xFFFFFFFF)
val HyperSurfaceContainerHighLight = Color(0xFFE8E8E8)
val HyperSurfaceVariantLight = Color(0xFFECECEC)
val HyperOnBackgroundLight = Color(0xFF191919)
val HyperOnBackgroundVariantLight = Color(0xFF525252)
val HyperOutlineLight = Color(0xFFD9D9D9)
val HyperControlOutlineLight = Color(0xFF767676)
val HyperDividerLight = Color(0xFFE5E5E5)

val HyperAccentDark = Color(0xFFFF784E)
val HyperAccentVariantDark = Color(0xFFE85A2F)
val HyperAccentContainerDark = Color(0xFF3A1D14)
val HyperBackgroundDark = Color(0xFF000000)
val HyperSurfaceContainerDark = Color(0xFF1C1C1E)
val HyperSurfaceContainerHighDark = Color(0xFF242426)
val HyperSurfaceVariantDark = Color(0xFF2C2C2E)
val HyperOnBackgroundDark = Color(0xFFF2F2F2)
val HyperOnBackgroundVariantDark = Color(0xFFB0B0B5)
val HyperOutlineDark = Color(0xFF404044)
val HyperControlOutlineDark = Color(0xFF8E8E93)
val HyperDividerDark = Color(0xFF343438)

val HyperAccentPrivate = Color(0xFFB77BFF)
val HyperAccentVariantPrivate = Color(0xFF7C3AED)
val HyperAccentContainerPrivate = Color(0xFF2E1E4F)
val HyperBackgroundPrivate = Color(0xFF090612)
val HyperSurfaceContainerPrivate = Color(0xFF171126)
val HyperSurfaceContainerHighPrivate = Color(0xFF221938)
val HyperSurfaceVariantPrivate = Color(0xFF2B2046)
val HyperOnBackgroundPrivate = Color(0xFFF4EEFF)
val HyperOnBackgroundVariantPrivate = Color(0xFFBEB0DF)
val HyperOutlinePrivate = Color(0xFF3A2C5C)
val HyperControlOutlinePrivate = Color(0xFF9A8AC4)
val HyperDividerPrivate = Color(0xFF2E224A)

val HyperSuccess = Color(0xFF16A34A)
val HyperWarning = Color(0xFFF59E0B)
val HyperDanger = Color(0xFFEF4444)

// Compatibility aliases & frozen exports consumed across modules
val BackgroundLight = HyperBackgroundLight
val SurfaceLight = HyperSurfaceContainerLight
val SurfaceSecondaryLight = HyperSurfaceVariantLight
val SurfaceMutedLight = HyperSurfaceContainerHighLight
val TextPrimaryLight = HyperOnBackgroundLight
val TextSecondaryLight = HyperOnBackgroundVariantLight
val BorderLight = HyperOutlineLight
val BorderSubtleLight = HyperDividerLight

val BackgroundDark = HyperBackgroundDark
val SurfaceDark = HyperSurfaceContainerDark
val SurfaceSecondaryDark = HyperSurfaceContainerHighDark
val SurfaceRaisedDark = HyperSurfaceVariantDark
val SurfaceMutedDark = Color(0xFF38383C)
val TextPrimaryDark = HyperOnBackgroundDark
val TextSecondaryDark = HyperOnBackgroundVariantDark
val BorderDark = HyperOutlineDark
val BorderSubtleDark = HyperDividerDark

val OverlayOnDark16 = Color(0x28FFFFFF)
val OverlayOnLight12 = Color(0x1E050506)
val ScrimDark = Color(0xFF07110B)

val ActionPrimaryLight = HyperAccentLight
val ActionPrimaryDark = HyperAccentDark
val AccentContainerLight = HyperAccentContainerLight
val AccentContainerDark = HyperAccentContainerDark
val ActionAccent = HyperAccentLight
val ActionStrong = HyperAccentVariantLight
val ActionSuccess = HyperSuccess
val UrlTrustColor = HyperSuccess

// Legacy onboarding color tokens retained until Phase 2 cleanup
val OnboardingPaper = Color(0xFFFFFCF7)
val OnboardingPaperRaised = Color(0xFFF4F8EF)
val OnboardingInk = Color(0xFF102118)
val OnboardingMutedInk = Color(0xFF526158)
val OnboardingGreen = Color(0xFF00A86B)
val OnboardingGreenDeep = Color(0xFF087A4B)
val OnboardingMintMist = Color(0x3326C281)
val OnboardingLeafLine = Color(0x1F087A4B)
val OnboardingBorder = Color(0xFFCEE4D4)

val PrivateAction = HyperAccentPrivate
val PrivateBackground = HyperBackgroundPrivate
val PrivateSurfaceDark = HyperSurfaceContainerPrivate
val PrivateAccent = HyperSurfaceContainerHighPrivate

val ZapYellow = Color(0xFFFFF35B)

val ErrorLight = Color(0xFFD92D20)
val ErrorDark = Color(0xFFFF8A80)
val ErrorSurfaceLight = Color(0xFFFFE4E2)
val ErrorSurfaceDark = Color(0xFF5C1B16)
