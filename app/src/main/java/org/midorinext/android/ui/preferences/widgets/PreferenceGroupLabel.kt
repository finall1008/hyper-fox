package org.midorinext.android.ui.preferences.widgets

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.SmallTitle

@Composable
fun PreferenceGroupLabel(
    @StringRes label: Int,
) {
    SmallTitle(
        text = stringResource(label),
        insideMargin = PaddingValues(start = 12.dp, top = 16.dp, end = 12.dp, bottom = 6.dp),
        modifier = Modifier.semantics { heading() },
    )
}
