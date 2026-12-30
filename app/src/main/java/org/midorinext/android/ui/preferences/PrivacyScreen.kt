package org.midorinext.android.ui.preferences

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aritxonly.teak.common.settings.TeakSettingsCard
import org.midorinext.android.R
import org.midorinext.android.preferences.app.DoHProvider
import org.midorinext.android.preferences.app.HttpsOnlyLevel
import org.midorinext.android.preferences.app.TrackingProtectionLevel
import org.midorinext.android.ui.preferences.widgets.PreferenceRadioSelectionPopupWithDescription
import org.midorinext.android.ui.preferences.widgets.PreferenceToggle
import org.midorinext.android.ui.preferences.widgets.RadioButtonOptionWithDescription

@Composable
fun PrivacyScreen(
    onClose: () -> Unit,
    viewModel: PreferencesViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val appPrefs by viewModel.appPreferences.collectAsStateWithLifecycle()

    PreferenceScreenScaffold(title = stringResource(R.string.privacy_settings)) {
        item(key = "privacy_protection") {
            TeakSettingsCard(stringResource(R.string.privacy_protection_category)) {
                PreferenceRadioSelectionPopupWithDescription(
                    label = R.string.settings_enhanced_tracking_protection_label,
                    options = remember {
                        listOf(
                            RadioButtonOptionWithDescription(
                                TrackingProtectionLevel.STANDARD,
                                R.string.settings_tracking_protection_standard,
                                R.string.settings_tracking_protection_standard_desc,
                            ),
                            RadioButtonOptionWithDescription(
                                TrackingProtectionLevel.STRICT,
                                R.string.settings_tracking_protection_strict,
                                R.string.settings_tracking_protection_strict_desc,
                            ),
                            RadioButtonOptionWithDescription(
                                TrackingProtectionLevel.CUSTOM,
                                R.string.settings_tracking_protection_custom,
                                R.string.settings_tracking_protection_custom_desc,
                            ),
                        )
                    },
                    value = appPrefs.trackingProtectionLevel,
                    onValueChange = viewModel::updateTrackingProtectionLevel,
                )

                PreferenceRadioSelectionPopupWithDescription(
                    label = R.string.settings_https_only_mode_label,
                    options = remember {
                        listOf(
                            RadioButtonOptionWithDescription(
                                HttpsOnlyLevel.OFF,
                                R.string.settings_https_only_off,
                                R.string.settings_https_only_off_desc,
                            ),
                            RadioButtonOptionWithDescription(
                                HttpsOnlyLevel.ALL_TABS,
                                R.string.settings_https_only_all_tabs,
                            ),
                            RadioButtonOptionWithDescription(
                                HttpsOnlyLevel.PRIVATE_TABS,
                                R.string.settings_https_only_private_tabs,
                            ),
                        )
                    },
                    value = appPrefs.httpsOnlyLevel,
                    onValueChange = viewModel::updateHttpsOnlyLevel,
                )

                PreferenceRadioSelectionPopupWithDescription(
                    label = R.string.settings_dns_over_https_label,
                    options = remember {
                        listOf(
                            RadioButtonOptionWithDescription(
                                DoHProvider.DOH_DEFAULT,
                                R.string.settings_dns_over_https_default,
                                R.string.settings_dns_over_https_default_desc,
                            ),
                            RadioButtonOptionWithDescription(
                                DoHProvider.DOH_INCREASED_PROTECTION,
                                R.string.settings_dns_over_https_increased,
                                R.string.settings_dns_over_https_increased_desc,
                            ),
                            RadioButtonOptionWithDescription(
                                DoHProvider.DOH_MAX_PROTECTION,
                                R.string.settings_dns_over_https_max,
                                R.string.settings_dns_over_https_max_desc,
                            ),
                            RadioButtonOptionWithDescription(
                                DoHProvider.DOH_OFF,
                                R.string.settings_https_only_off,
                            ),
                        )
                    },
                    value = appPrefs.dohProvider,
                    onValueChange = viewModel::updateDohProvider,
                )
            }
        }

        item(key = "privacy_advanced") {
            TeakSettingsCard(stringResource(R.string.privacy_advanced_category)) {
                PreferenceToggle(
                    label = R.string.settings_tracking_protection_strict,
                    description = R.string.settings_tracking_protection_strict_desc,
                    value = appPrefs.privacyStrictTrackingProtection,
                    onValueChange = viewModel::updateStrictTrackingProtection,
                )
                PreferenceToggle(
                    label = R.string.privacy_setting_fingerprinting_label,
                    value = appPrefs.privacyFingerprintingProtection,
                    onValueChange = viewModel::updateFingerprintingProtection,
                )
                PreferenceToggle(
                    label = R.string.privacy_setting_gpc_label,
                    value = appPrefs.privacyGlobalPrivacyControl,
                    onValueChange = viewModel::updateGlobalPrivacyControl,
                )
                PreferenceToggle(
                    label = R.string.privacy_setting_cookie_partitioning_label,
                    value = appPrefs.privacyCookiePartitioning,
                    onValueChange = viewModel::updateCookiePartitioning,
                )
            }
        }

        item(key = "privacy_password_mode") {
            PasswordManagerModeSelectorCard(
                currentMode = appPrefs.passwordManagerMode,
                onSelectMode = viewModel::updatePasswordManagerMode,
            )
        }

        item(key = "privacy_autofill_shortcut") {
            TeakSettingsCard(stringResource(R.string.hyperfox_pwd_system_settings_section)) {
                SettingsNavRow(
                    label = R.string.hyperfox_pwd_open_autofill_settings,
                    description = stringResource(R.string.hyperfox_pwd_open_autofill_settings_desc),
                    leadingIcon = R.drawable.icons_password,
                    trailingIcon = R.drawable.icons_open,
                    onClicked = { openSystemAutofillOrCredentialSettings(context) },
                )
            }
        }
    }
}
