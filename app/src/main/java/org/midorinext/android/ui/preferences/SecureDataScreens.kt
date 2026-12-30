package org.midorinext.android.ui.preferences

import android.app.KeyguardManager
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aritxonly.teak.common.chrome.TeakLoadingRow
import com.aritxonly.teak.common.modal.AlertDialog
import com.aritxonly.teak.common.modal.TextButton
import com.aritxonly.teak.common.settings.TeakSettingsCard
import mozilla.components.concept.storage.Address
import mozilla.components.concept.storage.CreditCard
import mozilla.components.concept.storage.Login
import org.midorinext.android.R
import org.midorinext.android.ext.activity
import org.midorinext.android.ui.theme.HyperDanger
import org.midorinext.android.ui.widgets.HyperCard
import org.midorinext.android.ui.widgets.HyperPrimaryButton
import org.midorinext.android.ui.widgets.HyperSecondaryButton
import org.midorinext.android.ui.widgets.HyperSectionLabel
import org.midorinext.android.ui.widgets.HyperTagPill
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.YearMonth

@Composable
fun SavedPasswordsScreen(
    viewModel: SecureDataViewModel = hiltViewModel(),
    preferencesViewModel: PreferencesViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val appPrefs by preferencesViewModel.appPreferences.collectAsStateWithLifecycle()

    SecureUnlockGate(
        title = stringResource(R.string.settings_saved_passwords),
        onUnlocked = viewModel::loadPasswords,
    ) {
        PreferenceScreenScaffold(
            title = stringResource(R.string.settings_saved_passwords),
            subtitle = stringResource(R.string.secure_items_count, state.logins.size),
        ) {
            item(key = "pwd_mode_card") {
                PasswordManagerModeSelectorCard(
                    currentMode = appPrefs.passwordManagerMode,
                    onSelectMode = preferencesViewModel::updatePasswordManagerMode,
                )
            }

            item(key = "pwd_system_link") {
                TeakSettingsCard {
                    SettingsNavRow(
                        label = R.string.hyperfox_pwd_open_autofill_settings,
                        description = stringResource(R.string.hyperfox_pwd_open_autofill_settings_desc),
                        leadingIcon = R.drawable.icons_password,
                        trailingIcon = R.drawable.icons_open,
                        onClicked = { openSystemAutofillOrCredentialSettings(context) },
                    )
                }
            }

            item(key = "pwd_status") {
                Spacer(Modifier.height(12.dp))
                SecureStatusHeader(
                    title = stringResource(R.string.passwords_vault_title),
                    description = stringResource(R.string.passwords_vault_description),
                    count = state.logins.size,
                )
                StateMessage(state)
            }

            if (!state.loading && state.logins.isEmpty()) {
                item(key = "pwd_empty") {
                    Spacer(Modifier.height(12.dp))
                    SecureEmptyState(
                        title = stringResource(R.string.passwords_empty),
                        description = stringResource(R.string.passwords_empty_description),
                    )
                }
            } else {
                items(
                    count = state.logins.size,
                    key = { idx -> state.logins[idx].guid },
                ) { idx ->
                    val login = state.logins[idx]
                    Spacer(Modifier.height(12.dp))
                    LoginCard(login = login, onDelete = { viewModel.deleteLogin(login.guid) })
                }
            }
        }
    }
}

@Composable
fun SavedAutofillScreen(viewModel: SecureDataViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = MiuixTheme.colorScheme
    var showCardDialog by remember { mutableStateOf(false) }
    var showAddressDialog by remember { mutableStateOf(false) }

    SecureUnlockGate(
        title = stringResource(R.string.settings_autofill_title),
        onUnlocked = viewModel::loadAutofill,
    ) {
        PreferenceScreenScaffold(
            title = stringResource(R.string.settings_autofill_title),
            subtitle = stringResource(R.string.secure_items_count, state.cards.size + state.addresses.size),
        ) {
            item(key = "autofill_header") {
                Spacer(Modifier.height(8.dp))
                SecureStatusHeader(
                    title = stringResource(R.string.autofill_vault_title),
                    description = stringResource(R.string.autofill_vault_description),
                    count = state.cards.size + state.addresses.size,
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HyperPrimaryButton(
                        text = stringResource(R.string.settings_autofill_add_card),
                        onClick = { showCardDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                    HyperSecondaryButton(
                        text = stringResource(R.string.settings_autofill_add_address),
                        onClick = { showAddressDialog = true },
                        modifier = Modifier.weight(1f),
                    )
                }
                StateMessage(state)
            }

            item(key = "cards_section") {
                Spacer(Modifier.height(10.dp))
                HyperSectionLabel(
                    text = stringResource(R.string.settings_autofill_cards),
                    trailing = "${state.cards.size}",
                )
                Text(
                    text = stringResource(R.string.card_security_code_note),
                    fontSize = 12.5.sp,
                    color = colors.onBackgroundVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
                if (!state.loading && state.cards.isEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    SecureEmptyState(
                        title = stringResource(R.string.saved_cards_empty),
                        description = stringResource(R.string.saved_cards_empty_description),
                    )
                }
            }

            items(
                count = state.cards.size,
                key = { idx -> "card_${state.cards[idx].guid}" },
            ) { idx ->
                val card = state.cards[idx]
                Spacer(Modifier.height(8.dp))
                CreditCardRow(card = card, onDelete = { viewModel.deleteCard(card.guid) })
            }

            item(key = "addresses_section") {
                Spacer(Modifier.height(10.dp))
                HyperSectionLabel(
                    text = stringResource(R.string.settings_autofill_addresses),
                    trailing = "${state.addresses.size}",
                )
                if (!state.loading && state.addresses.isEmpty()) {
                    SecureEmptyState(
                        title = stringResource(R.string.saved_addresses_empty),
                        description = stringResource(R.string.saved_addresses_empty_description),
                    )
                }
            }

            items(
                count = state.addresses.size,
                key = { idx -> "addr_${state.addresses[idx].guid}" },
            ) { idx ->
                val address = state.addresses[idx]
                Spacer(Modifier.height(8.dp))
                AddressRow(address = address, onDelete = { viewModel.deleteAddress(address.guid) })
            }
        }
    }

    if (showCardDialog) {
        AddCardDialog(
            onDismiss = { showCardDialog = false },
            onSave = { name, number, month, year ->
                viewModel.addCard(name, number, month, year)
                showCardDialog = false
            },
        )
    }
    if (showAddressDialog) {
        AddAddressDialog(
            onDismiss = { showAddressDialog = false },
            onSave = {
                viewModel.addAddress(it)
                showAddressDialog = false
            },
        )
    }
}

@Composable
private fun SecureUnlockGate(
    title: String,
    onUnlocked: () -> Unit,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val activity = context.activity
    val colors = MiuixTheme.colorScheme
    var unlocked by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val unlockSubtitle = stringResource(R.string.secure_unlock_subtitle)
    val noScreenLock = stringResource(R.string.secure_unlock_no_screen_lock)

    val authenticate = remember(activity, title, unlockSubtitle, noScreenLock) {
        {
            val keyguardManager = ContextCompat.getSystemService(context, KeyguardManager::class.java)
            if (activity == null || keyguardManager?.isDeviceSecure != true) {
                error = noScreenLock
            } else {
                val executor = ContextCompat.getMainExecutor(context)
                val prompt = BiometricPrompt(
                    activity,
                    executor,
                    object : BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                            unlocked = true
                            error = null
                            onUnlocked()
                        }

                        override fun onAuthenticationError(code: Int, message: CharSequence) {
                            error = message.toString()
                        }

                        override fun onAuthenticationFailed() {
                            error = context.getString(R.string.secure_unlock_failed)
                        }
                    },
                )
                val builder = BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setSubtitle(unlockSubtitle)
                    .setConfirmationRequired(false)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    builder.setAllowedAuthenticators(
                        BiometricManager.Authenticators.BIOMETRIC_STRONG or
                            BiometricManager.Authenticators.DEVICE_CREDENTIAL,
                    )
                } else {
                    @Suppress("DEPRECATION")
                    builder.setDeviceCredentialAllowed(true)
                }
                prompt.authenticate(builder.build())
            }
        }
    }

    LaunchedEffect(Unit) { authenticate() }

    if (unlocked) {
        content()
    } else {
        PreferenceScreenScaffold(title = title) {
            item(key = "unlock_card") {
                Spacer(Modifier.height(12.dp))
                HyperCard(horizontalMargin = 0.dp) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(colors.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.icons_lock),
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Text(
                            text = title,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.secure_unlock_description),
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = colors.onBackgroundVariant,
                        )
                        error?.let {
                            Text(
                                text = it,
                                fontSize = 13.5.sp,
                                color = HyperDanger,
                            )
                        }
                        HyperPrimaryButton(
                            text = stringResource(R.string.secure_unlock_action),
                            onClick = authenticate,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginCard(login: Login, onDelete: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    var showPassword by remember(login.guid) { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    HyperCard(horizontalMargin = 0.dp) {
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = login.origin,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Text(
                    text = login.username.ifBlank { stringResource(R.string.passwords_no_username) },
                    fontSize = 14.sp,
                    color = colors.onSurfaceSecondary,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = if (showPassword) login.password else "••••••••••••",
                        fontSize = 13.5.sp,
                        fontFamily = if (showPassword) FontFamily.Monospace else FontFamily.Default,
                        color = colors.onBackgroundVariant,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = { showPassword = !showPassword },
                        backgroundColor = colors.surfaceVariant,
                        cornerRadius = 18.dp,
                        minWidth = 36.dp,
                        minHeight = 36.dp,
                    ) {
                        Icon(
                            painter = painterResource(if (showPassword) R.drawable.icons_eye_off else R.drawable.icons_eye),
                            contentDescription = stringResource(
                                if (showPassword) R.string.passwords_hide else R.string.passwords_show,
                            ),
                            tint = colors.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            IconButton(
                onClick = { confirmDelete = true },
                minWidth = 36.dp,
                minHeight = 36.dp,
            ) {
                Icon(
                    painter = painterResource(R.drawable.icons_trash),
                    contentDescription = stringResource(R.string.passwords_delete),
                    tint = HyperDanger,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }

    if (confirmDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.passwords_delete_confirm),
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
        )
    }
}

@Composable
private fun CreditCardRow(card: CreditCard, onDelete: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    var confirmDelete by remember { mutableStateOf(false) }

    HyperCard(horizontalMargin = 0.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = card.billingName,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Text(
                    text = card.obfuscatedCardNumber,
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace,
                    color = colors.onBackgroundVariant,
                )
                Text(
                    text = stringResource(R.string.saved_cards_expires, card.expiryMonth, card.expiryYear),
                    fontSize = 12.5.sp,
                    color = colors.onBackgroundVariant,
                )
            }
            IconButton(
                onClick = { confirmDelete = true },
                minWidth = 36.dp,
                minHeight = 36.dp,
            ) {
                Icon(
                    painter = painterResource(R.drawable.icons_trash),
                    contentDescription = stringResource(R.string.saved_cards_delete),
                    tint = HyperDanger,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }

    if (confirmDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.saved_cards_delete_confirm),
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
        )
    }
}

@Composable
private fun AddressRow(address: Address, onDelete: () -> Unit) {
    val colors = MiuixTheme.colorScheme
    var confirmDelete by remember { mutableStateOf(false) }

    HyperCard(horizontalMargin = 0.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = address.name,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                Text(
                    text = address.streetAddress,
                    fontSize = 14.sp,
                    color = colors.onBackgroundVariant,
                )
                Text(
                    text = listOf(address.addressLevel2, address.addressLevel1, address.postalCode, address.country)
                        .filter(String::isNotBlank)
                        .joinToString(", "),
                    fontSize = 12.5.sp,
                    color = colors.onBackgroundVariant,
                )
            }
            IconButton(
                onClick = { confirmDelete = true },
                minWidth = 36.dp,
                minHeight = 36.dp,
            ) {
                Icon(
                    painter = painterResource(R.drawable.icons_trash),
                    contentDescription = stringResource(R.string.saved_addresses_delete),
                    tint = HyperDanger,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }

    if (confirmDelete) {
        ConfirmDeleteDialog(
            title = stringResource(R.string.saved_addresses_delete_confirm),
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                onDelete()
            },
        )
    }
}

@Composable
private fun AddCardDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Int) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    var name by remember { mutableStateOf("") }
    var number by remember { mutableStateOf("") }
    var month by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val now = remember { YearMonth.now() }
    val invalidCard = stringResource(R.string.saved_cards_invalid_number)
    val invalidExpiry = stringResource(R.string.saved_cards_invalid_expiry)
    val requiredFields = stringResource(R.string.secure_required_fields)

    AlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        miuixTitle = stringResource(R.string.saved_cards_add),
        renderTextContentInMiuix = true,
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    label = stringResource(R.string.saved_cards_cardholder),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                TextField(
                    value = number,
                    onValueChange = { value -> number = value.filter(Char::isDigit).take(19) },
                    label = stringResource(R.string.saved_cards_card_number),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TextField(
                        value = month,
                        onValueChange = { month = it.filter(Char::isDigit).take(2) },
                        label = stringResource(R.string.saved_cards_month),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    TextField(
                        value = year,
                        onValueChange = { year = it.filter(Char::isDigit).take(4) },
                        label = stringResource(R.string.saved_cards_year),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                error?.let { Text(it, color = HyperDanger, fontSize = 13.sp) }
                Text(
                    text = stringResource(R.string.saved_cards_encryption_note),
                    fontSize = 12.sp,
                    color = colors.onBackgroundVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val expiryMonth = month.toIntOrNull()
                    val expiryYear = year.toIntOrNull()
                    error = when {
                        name.isBlank() || number.isBlank() || month.isBlank() || year.isBlank() -> requiredFields
                        !isValidCardNumber(number) -> invalidCard
                        expiryMonth !in 1..12 || expiryYear == null ||
                            YearMonth.of(expiryYear, expiryMonth!!).isBefore(now) -> invalidExpiry
                        else -> null
                    }
                    if (error == null) onSave(name, number, expiryMonth!!, expiryYear!!)
                },
                miuixText = stringResource(R.string.passwords_save),
                primary = true,
            ) {}
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                miuixText = stringResource(R.string.passwords_cancel),
            ) {}
        },
    )
}

@Composable
private fun AddAddressDialog(onDismiss: () -> Unit, onSave: (AddressForm) -> Unit) {
    var name by remember { mutableStateOf("") }
    var street by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("") }
    var postalCode by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val requiredFields = stringResource(R.string.secure_required_fields)

    AlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        miuixTitle = stringResource(R.string.saved_addresses_add),
        renderTextContentInMiuix = true,
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                AddressField(name, { name = it }, R.string.saved_addresses_name)
                AddressField(street, { street = it }, R.string.saved_addresses_street)
                AddressField(city, { city = it }, R.string.saved_addresses_city)
                AddressField(region, { region = it }, R.string.saved_addresses_state)
                AddressField(postalCode, { postalCode = it }, R.string.saved_addresses_zip)
                AddressField(country, { country = it }, R.string.saved_addresses_country)
                AddressField(phone, { phone = it }, R.string.saved_addresses_phone, KeyboardType.Phone)
                AddressField(email, { email = it }, R.string.saved_addresses_email, KeyboardType.Email)
                error?.let { Text(it, color = HyperDanger, fontSize = 13.sp) }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isBlank() || street.isBlank() || city.isBlank() || country.isBlank()) {
                        error = requiredFields
                    } else {
                        onSave(AddressForm(name, street, city, region, postalCode, country, phone, email))
                    }
                },
                miuixText = stringResource(R.string.passwords_save),
                primary = true,
            ) {}
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                miuixText = stringResource(R.string.passwords_cancel),
            ) {}
        },
    )
}

@Composable
private fun AddressField(
    value: String,
    onValueChange: (String) -> Unit,
    label: Int,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = stringResource(label),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SecureStatusHeader(title: String, description: String, count: Int) {
    val colors = MiuixTheme.colorScheme
    HyperCard(horizontalMargin = 0.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                HyperTagPill(
                    text = stringResource(R.string.secure_items_count, count),
                    tint = colors.primary,
                )
            }
            Text(
                text = description,
                fontSize = 13.5.sp,
                lineHeight = 19.sp,
                color = colors.onBackgroundVariant,
            )
        }
    }
}

@Composable
private fun StateMessage(state: SecureDataUiState) {
    if (state.loading) {
        TeakLoadingRow(verticalPadding = 20.dp)
    }
    state.error?.let {
        Text(
            text = stringResource(R.string.secure_storage_error),
            fontSize = 13.5.sp,
            color = HyperDanger,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun SecureEmptyState(title: String, description: String) {
    val colors = MiuixTheme.colorScheme
    HyperCard(horizontalMargin = 0.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                fontSize = 15.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Text(
                text = description,
                fontSize = 13.5.sp,
                color = colors.onBackgroundVariant,
            )
        }
    }
}

@Composable
private fun ConfirmDeleteDialog(title: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        show = true,
        onDismissRequest = onDismiss,
        miuixTitle = title,
        miuixSummary = stringResource(R.string.secure_delete_irreversible),
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                miuixText = stringResource(R.string.passwords_delete),
                destructive = true,
            ) {}
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                miuixText = stringResource(R.string.passwords_cancel),
            ) {}
        },
    )
}
