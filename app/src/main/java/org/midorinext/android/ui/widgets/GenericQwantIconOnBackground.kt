package org.midorinext.android.ui.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import org.midorinext.android.R
import org.midorinext.android.ui.theme.HyperAccentDark
import org.midorinext.android.ui.theme.HyperAccentLight
import org.midorinext.android.ui.theme.HyperAccentVariantLight

@Composable
fun GenericMidoriIconOnBackground(
    shape: Shape,
    modifier: Modifier = Modifier,
    color: Color,
    bgColor: Color,
) {
    val useBrandGradient = bgColor == HyperAccentLight || bgColor == Color.Unspecified
    val bgModifier = if (useBrandGradient) {
        Modifier.background(
            brush = Brush.linearGradient(
                colors = listOf(HyperAccentDark, HyperAccentLight, HyperAccentVariantLight),
            ),
            shape = shape,
        )
    } else {
        Modifier.background(bgColor, shape)
    }
    val resolvedTint = when {
        color != Color.Unspecified -> color
        useBrandGradient -> Color.White
        else -> HyperAccentLight
    }

    Box(
        modifier = modifier
            .clip(shape)
            .then(bgModifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(id = R.drawable.icons_internet),
            contentDescription = "HyperFox",
            tint = resolvedTint,
            modifier = Modifier
                .fillMaxSize()
                .padding(5.dp),
        )
    }
}
