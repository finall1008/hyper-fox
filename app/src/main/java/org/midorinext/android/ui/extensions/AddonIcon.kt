package org.midorinext.android.ui.extensions

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import org.midorinext.android.R
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun AddonIcon(
    iconUrl: String?,
    installedIcon: Bitmap? = null,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp,
    fallbackIconSize: Dp = 28.dp,
) {
    val colors = MiuixTheme.colorScheme
    val safeIconUrl = remember(iconUrl) { iconUrl?.takeIf { it.isNotBlank() } }
    val shape = remember(cornerRadius) { TeakContinuousCornerShape(cornerRadius) }

    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        if (installedIcon != null) {
            Image(
                bitmap = installedIcon.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else if (safeIconUrl != null) {
            AsyncImage(
                model = safeIconUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                error = painterResource(id = R.drawable.icons_extension),
                fallback = painterResource(id = R.drawable.icons_extension),
            )
        } else {
            FallbackAddonIcon(fallbackIconSize = fallbackIconSize)
        }
    }
}

@Composable
private fun FallbackAddonIcon(fallbackIconSize: Dp) {
    val colors = MiuixTheme.colorScheme
    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        Icon(
            painter = painterResource(R.drawable.icons_extension),
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(fallbackIconSize),
        )
    }
}
