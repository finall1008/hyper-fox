package org.midorinext.android.ui.preferences

import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.pm.PackageInfoCompat
import com.aritxonly.teak.common.chrome.TeakContinuousCornerShape
import com.aritxonly.teak.common.settings.TeakSettingsValueRow
import org.midorinext.android.BuildConfig
import org.midorinext.android.R
import org.midorinext.android.ui.widgets.MidoriIconOnBackground
import org.mozilla.geckoview.BuildConfig as GeckoBuildConfig
import top.yukonga.miuix.kmp.basic.BasicComponent

@Composable
fun AppDetailsPreference() {
    val context = LocalContext.current

    val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.packageManager.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo(context.packageName, 0)
    }
    val version = packageInfo.versionName.orEmpty()
    val codename = BuildConfig.RELEASE_CODENAME
    val displayVersion = if (version.isNotEmpty() && codename.isNotEmpty()) {
        "$version (\"$codename\")"
    } else {
        version
    }

    BasicComponent(
        title = stringResource(R.string.hyperfox_app_name),
        summary = stringResource(
            R.string.hyperfox_version_detail,
            displayVersion,
            PackageInfoCompat.getLongVersionCode(packageInfo).toString(),
            GeckoBuildConfig.MOZ_APP_VERSION,
        ),
        startAction = {
            MidoriIconOnBackground(
                shape = TeakContinuousCornerShape(10.dp),
                modifier = Modifier.size(34.dp),
            )
        },
    )
    TeakSettingsValueRow(
        title = stringResource(R.string.hyperfox_ui_engine_label),
        value = stringResource(R.string.hyperfox_ui_engine_value),
    )
}
