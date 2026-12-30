package org.midorinext.android.ui.browser.home

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import org.midorinext.android.preferences.app.HomeShortcutShape

fun homeShortcutIconShape(shape: HomeShortcutShape): Shape = when (shape) {
    HomeShortcutShape.HOME_SHORTCUT_CIRCLE -> CircleShape
    HomeShortcutShape.HOME_SHORTCUT_SQUARE -> RectangleShape
    else -> TeakContinuousCornerShape(14.dp)
}
