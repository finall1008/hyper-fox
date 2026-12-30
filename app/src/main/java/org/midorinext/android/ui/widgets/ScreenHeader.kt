package org.midorinext.android.ui.widgets

import android.content.res.Configuration.UI_MODE_NIGHT_YES
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.midorinext.android.R
import org.midorinext.android.ui.theme.MidoriBrowserTheme
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ScreenHeader(
    title: String,
    @DrawableRes icon: Int? = null,
    scrollableState: ScrollableState? = null,
    actions: @Composable () -> Unit = {},
) {
    val backPressedDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val colors = MiuixTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(56.dp)
                .padding(horizontal = 4.dp),
        ) {
            IconButton(onClick = { backPressedDispatcher?.onBackPressed() }) {
                Icon(
                    painter = painterResource(id = R.drawable.icons_arrow_backward),
                    contentDescription = stringResource(R.string.nav_back),
                    tint = colors.onSurface,
                )
            }

            if (icon != null) {
                Icon(
                    painter = painterResource(id = icon),
                    contentDescription = title,
                    tint = colors.primary,
                    modifier = Modifier.padding(end = 6.dp),
                )
            }

            Text(
                text = title,
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )

            actions()
        }
        if (scrollableState?.canScrollBackward == true) {
            HorizontalDivider()
        }
    }
}

@Preview
@Composable
fun ScreenHeaderPreviewTitleOnly() {
    MidoriBrowserTheme {
        ScreenHeader(title = "HyperFox")
    }
}

@Preview(uiMode = UI_MODE_NIGHT_YES)
@Composable
fun ScreenHeaderPreviewTitleOnlyNight() {
    MidoriBrowserTheme {
        ScreenHeader(title = "HyperFox")
    }
}
