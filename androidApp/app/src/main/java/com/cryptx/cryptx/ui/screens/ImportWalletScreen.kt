package com.cryptx.cryptx.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cryptx.cryptx.di.viewmodel.ImportWalletStep
import com.cryptx.cryptx.di.viewmodel.WalletSetupViewModel
import com.cryptx.cryptx.ui.components.PrimaryButton
import com.cryptx.cryptx.ui.components.ScreenHeader
import com.cryptx.cryptx.ui.theme.*

@Composable
fun ImportWalletScreen(
    viewModel: WalletSetupViewModel,
    onBackClick: () -> Unit,
    onWalletImported: () -> Unit
) {
    val state by viewModel.importState.collectAsState()

    // Navigate when done
    LaunchedEffect(state.step) {
        if (state.step == ImportWalletStep.DONE) {
            onWalletImported()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("import_wallet_screen")
    ) {
        ScreenHeader(
            title = when (state.step) {
                ImportWalletStep.NAME -> "Import Wallet"
                ImportWalletStep.PIN -> "Set PIN"
                ImportWalletStep.MNEMONIC -> "Recovery Phrase"
                ImportWalletStep.DONE -> "Done"
            },
            onBackClick = {
                if (state.step == ImportWalletStep.NAME) onBackClick()
                else viewModel.goBackImportStep()
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when (state.step) {
                ImportWalletStep.NAME -> ImportNameStep(state.walletName, state.error, viewModel)
                ImportWalletStep.PIN -> ImportPinStep(state.pin, state.confirmPin, state.error, viewModel)
                ImportWalletStep.MNEMONIC -> ImportMnemonicStep(
                    state.mnemonicInput, state.isImporting, state.error, viewModel
                )
                ImportWalletStep.DONE -> { /* auto-navigating */ }
            }
        }
    }
}

@Composable
private fun ImportNameStep(
    walletName: String,
    error: String?,
    viewModel: WalletSetupViewModel
) {
    Spacer(modifier = Modifier.height(24.dp))

    Text(
        text = "Name your imported wallet",
        fontSize = 16.sp,
        color = TextSecondary
    )

    OutlinedTextField(
        value = walletName,
        onValueChange = { viewModel.setImportWalletName(it) },
        label = { Text("Wallet Name", color = TextSecondary) },
        placeholder = { Text("My Imported Wallet", color = TextMuted) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("import_wallet_name_input"),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Primary,
            unfocusedBorderColor = OnBackground.copy(alpha = 0.3f),
            focusedTextColor = OnBackground,
            unfocusedTextColor = OnBackground,
            cursorColor = Primary
        ),
        shape = MaterialTheme.shapes.medium,
        singleLine = true
    )

    if (error != null) {
        Text(text = error, color = Error, fontSize = 12.sp, modifier = Modifier.testTag("error_text"))
    }

    Spacer(modifier = Modifier.height(16.dp))

    PrimaryButton(
        text = "Continue",
        onClick = { viewModel.proceedImportStep() },
        enabled = walletName.isNotBlank(),
        modifier = Modifier.testTag("continue_button")
    )
}

@Composable
private fun ImportPinStep(
    pin: String,
    confirmPin: String,
    error: String?,
    viewModel: WalletSetupViewModel
) {
    Spacer(modifier = Modifier.height(24.dp))

    Text(
        text = "Secure your wallet with a PIN",
        fontSize = 16.sp,
        color = TextSecondary
    )

    OutlinedTextField(
        value = pin,
        onValueChange = { viewModel.setImportPin(it) },
        label = { Text("PIN", color = TextSecondary) },
        placeholder = { Text("Enter PIN (min 4 digits)", color = TextMuted) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pin_input"),
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Primary,
            unfocusedBorderColor = OnBackground.copy(alpha = 0.3f),
            focusedTextColor = OnBackground,
            unfocusedTextColor = OnBackground,
            cursorColor = Primary
        ),
        shape = MaterialTheme.shapes.medium,
        singleLine = true
    )

    OutlinedTextField(
        value = confirmPin,
        onValueChange = { viewModel.setImportConfirmPin(it) },
        label = { Text("Confirm PIN", color = TextSecondary) },
        placeholder = { Text("Re-enter PIN", color = TextMuted) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("confirm_pin_input"),
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Primary,
            unfocusedBorderColor = OnBackground.copy(alpha = 0.3f),
            focusedTextColor = OnBackground,
            unfocusedTextColor = OnBackground,
            cursorColor = Primary
        ),
        shape = MaterialTheme.shapes.medium,
        singleLine = true
    )

    if (error != null) {
        Text(text = error, color = Error, fontSize = 12.sp, modifier = Modifier.testTag("error_text"))
    }

    Spacer(modifier = Modifier.height(16.dp))

    PrimaryButton(
        text = "Continue",
        onClick = { viewModel.proceedImportStep() },
        enabled = pin.length >= 4 && confirmPin.isNotEmpty(),
        modifier = Modifier.testTag("continue_button")
    )
}

@Composable
private fun ImportMnemonicStep(
    mnemonicInput: String,
    isImporting: Boolean,
    error: String?,
    viewModel: WalletSetupViewModel
) {
    Spacer(modifier = Modifier.height(16.dp))

    Text(
        text = "Enter your 12 or 24-word recovery phrase",
        fontSize = 16.sp,
        color = TextSecondary
    )

    OutlinedTextField(
        value = mnemonicInput,
        onValueChange = { viewModel.setMnemonicInput(it) },
        label = { Text("Recovery Phrase", color = TextSecondary) },
        placeholder = { Text("word1 word2 word3 ...", color = TextMuted) },
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .testTag("mnemonic_input"),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Primary,
            unfocusedBorderColor = OnBackground.copy(alpha = 0.3f),
            focusedTextColor = OnBackground,
            unfocusedTextColor = OnBackground,
            cursorColor = Primary
        ),
        shape = MaterialTheme.shapes.medium,
        maxLines = 6
    )

    val wordCount = mnemonicInput.trim().split("\\s+".toRegex()).filter { it.isNotBlank() }.size
    Text(
        text = "$wordCount words entered",
        fontSize = 12.sp,
        color = if (wordCount in listOf(12, 24)) Success else TextSecondary
    )

    if (error != null) {
        Text(text = error, color = Error, fontSize = 12.sp, modifier = Modifier.testTag("error_text"))
    }

    if (isImporting) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = Primary)
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    PrimaryButton(
        text = if (isImporting) "Importing..." else "Import Wallet",
        onClick = { viewModel.proceedImportStep() },
        enabled = !isImporting && wordCount in listOf(12, 24),
        modifier = Modifier.testTag("import_button")
    )

    Spacer(modifier = Modifier.height(24.dp))
}
