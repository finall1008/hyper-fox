package org.midorinext.android.ui.widgets

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource

@Composable
fun BigButton(
    @StringRes text: Int,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    HyperPrimaryButton(
        text = stringResource(id = text),
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = icon,
    )
}
