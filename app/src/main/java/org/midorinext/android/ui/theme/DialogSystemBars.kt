package org.midorinext.android.ui.theme

import androidx.compose.runtime.Composable

/**
 * Compatibility no-op: TeakUI modal hosts (MiuixBottomSheet, WindowDialog, TeakAnchoredGlassMenu)
 * manage system bar appearance automatically via `matchSystemBars`.
 */
@Composable
internal fun MidoriDialogSystemBars() = Unit
