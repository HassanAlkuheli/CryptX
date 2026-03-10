package com.cryptx.cryptx.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cryptx.cryptx.di.viewmodel.CreateWalletStep
import com.cryptx.cryptx.di.viewmodel.WalletSetupViewModel
import com.cryptx.cryptx.ui.components.PrimaryButton
import com.cryptx.cryptx.ui.components.ScreenHeader
import com.cryptx.cryptx.ui.components.SecondaryButton
import com.cryptx.cryptx.ui.theme.*

@Composable
fun CreateWalletScreen(
    viewModel: WalletSetupViewModel,
    onBackClick: () -> Unit,
    onWalletCreated: () -> Unit
) {
    val state by viewModel.createState.collectAsState()

    // Navigate when done
    LaunchedEffect(state.step) {
        if (state.step == CreateWalletStep.DONE) {
            onWalletCreated()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("create_wallet_screen")
    ) {
        ScreenHeader(
            title = when (state.step) {
                CreateWalletStep.NAME -> "Create Wallet"
                CreateWalletStep.PIN -> "Set PIN"
                CreateWalletStep.MNEMONIC -> "Recovery Phrase"
                CreateWalletStep.CONFIRM -> "Confirm Backup"
                CreateWalletStep.DONE -> "Done"
            },
            onBackClick = {
                if (state.step == CreateWalletStep.NAME) onBackClick()
                else viewModel.goBackCreateStep()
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
                CreateWalletStep.NAME -> NameStep(state.walletName, state.error, viewModel)
                CreateWalletStep.PIN -> PinStep(state.pin, state.confirmPin, state.error, state.isCreating, viewModel)
                CreateWalletStep.MNEMONIC -> MnemonicStep(state.mnemonic, state.isCreating, viewModel)
                CreateWalletStep.CONFIRM -> ConfirmStep(viewModel)
                CreateWalletStep.DONE -> { /* auto-navigating */ }
            }
        }
    }
}

@Composable
private fun NameStep(
    walletName: String,
    error: String?,
    viewModel: WalletSetupViewModel
) {
    Spacer(modifier = Modifier.height(24.dp))

    Text(
        text = "Give your wallet a name",
        fontSize = 16.sp,
        color = TextSecondary
    )

    OutlinedTextField(
        value = walletName,
        onValueChange = { viewModel.setCreateWalletName(it) },
        label = { Text("Wallet Name", color = TextSecondary) },
        placeholder = { Text("My Wallet", color = TextMuted) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wallet_name_input"),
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
        onClick = { viewModel.proceedCreateStep() },
        enabled = walletName.isNotBlank(),
        modifier = Modifier.testTag("continue_button")
    )
}

@Composable
private fun PinStep(
    pin: String,
    confirmPin: String,
    error: String?,
    isCreating: Boolean,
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
        onValueChange = { viewModel.setCreatePin(it) },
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
        onValueChange = { viewModel.setCreateConfirmPin(it) },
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
        text = if (isCreating) "Create Wallet ..." else "Create Wallet",
        onClick = { viewModel.proceedCreateStep() },
        enabled = pin.length >= 4 && confirmPin.isNotEmpty() && !isCreating,
        modifier = Modifier.testTag("create_button")
    )
}

@Composable
private fun MnemonicStep(
    mnemonic: List<String>,
    isCreating: Boolean,
    viewModel: WalletSetupViewModel
) {
    val clipboardManager = LocalClipboardManager.current

    if (isCreating) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = Primary)
        }
        return
    }

    Spacer(modifier = Modifier.height(16.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Error.copy(alpha = 0.1f)),
        shape = MaterialTheme.shapes.medium
    ) {
        Text(
            text = "Write down these words in order and store them safely. This is the ONLY way to recover your wallet.",
            fontSize = 13.sp,
            color = Error,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(12.dp)
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    // Mnemonic grid
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mnemonic_card"),
        colors = CardDefaults.cardColors(containerColor = Surface),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            mnemonic.chunked(3).forEachIndexed { rowIndex, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    row.forEachIndexed { colIndex, word ->
                        val index = rowIndex * 3 + colIndex + 1
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .border(
                                    width = 1.dp,
                                    color = Zinc700,
                                    shape = MaterialTheme.shapes.small
                                )
                                .padding(8.dp)
                        ) {
                            Text(
                                text = "$index. $word",
                                fontSize = 13.sp,
                                color = OnSurface,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
                if (rowIndex < mnemonic.chunked(3).size - 1) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    SecondaryButton(
        text = "Copy to Clipboard",
        onClick = {
            clipboardManager.setText(AnnotatedString(mnemonic.joinToString(" ")))
        }
    )

    Spacer(modifier = Modifier.height(8.dp))

    PrimaryButton(
        text = "I've Saved My Recovery Phrase",
        onClick = { viewModel.proceedCreateStep() },
        modifier = Modifier.testTag("saved_phrase_button")
    )

    Spacer(modifier = Modifier.height(24.dp))
}

@Composable
private fun ConfirmStep(viewModel: WalletSetupViewModel) {
    Spacer(modifier = Modifier.height(24.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Success.copy(alpha = 0.1f)),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Wallet Created!",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Success,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("success_text")
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Your wallet has been created and secured. You can now start using CryptX.",
                fontSize = 14.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }

    Spacer(modifier = Modifier.height(24.dp))

    PrimaryButton(
        text = "Go to Dashboard",
        onClick = { viewModel.proceedCreateStep() },
        modifier = Modifier.testTag("go_dashboard_button")
    )
}
