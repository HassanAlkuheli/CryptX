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
import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.di.viewmodel.SendStep
import com.cryptx.cryptx.di.viewmodel.TransactionFlowViewModel
import com.cryptx.cryptx.ui.components.PrimaryButton
import com.cryptx.cryptx.ui.components.ScreenHeader
import com.cryptx.cryptx.ui.components.SecondaryButton
import com.cryptx.cryptx.ui.theme.*

private val sendChains = listOf(
    Chain.ETHEREUM,
    Chain.BITCOIN,
    Chain.SOLANA,
    Chain.POLYGON,
    Chain.BNB_CHAIN
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendScreen(
    viewModel: TransactionFlowViewModel,
    onBackClick: () -> Unit,
    onSuccess: () -> Unit,
    initialChain: String? = null
) {
    val state by viewModel.state.collectAsState()

    // Set initial chain
    LaunchedEffect(initialChain) {
        if (initialChain != null) {
            val chain = try { Chain.valueOf(initialChain) } catch (_: Exception) { Chain.ETHEREUM }
            viewModel.selectChain(chain)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("send_screen")
    ) {
        ScreenHeader(
            title = when (state.step) {
                SendStep.INPUT -> "Send"
                SendStep.CONFIRM -> "Confirm Transaction"
                SendStep.SENDING -> "Sending..."
                SendStep.SUCCESS -> "Success"
                SendStep.ERROR -> "Error"
            },
            onBackClick = {
                when (state.step) {
                    SendStep.INPUT -> onBackClick()
                    SendStep.CONFIRM -> viewModel.goBack()
                    SendStep.ERROR -> viewModel.goBack()
                    SendStep.SUCCESS -> onSuccess()
                    SendStep.SENDING -> { /* can't go back while sending */ }
                }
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
                SendStep.INPUT -> SendInputStep(viewModel, state)
                SendStep.CONFIRM -> SendConfirmStep(viewModel, state)
                SendStep.SENDING -> SendingStep()
                SendStep.SUCCESS -> SendSuccessStep(state.txHash, onSuccess)
                SendStep.ERROR -> SendErrorStep(state.error, viewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SendInputStep(
    viewModel: TransactionFlowViewModel,
    state: com.cryptx.cryptx.di.viewmodel.SendFlowState
) {
    // Chain selector
    Text(
        text = "Select Network",
        fontSize = 14.sp,
        color = TextSecondary
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        sendChains.forEach { chain ->
            FilterChip(
                selected = state.selectedChain == chain,
                onClick = { viewModel.selectChain(chain) },
                label = { Text(chain.symbol, fontSize = 12.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Primary,
                    selectedLabelColor = OnPrimary
                ),
                modifier = Modifier.testTag("send_chain_${chain.name}")
            )
        }
    }

    // Token selector (shows ERC-20 tokens for selected chain)
    if (state.availableTokens.size > 1) {
        Text(
            text = "Select Token",
            fontSize = 14.sp,
            color = TextSecondary
        )

        var tokenExpanded by remember { mutableStateOf(false) }
        val selectedLabel = state.selectedToken?.let { "${it.symbol} (${it.balanceFormatted})" }
            ?: "${state.selectedChain.symbol} (Native)"

        ExposedDropdownMenuBox(
            expanded = tokenExpanded,
            onExpandedChange = { tokenExpanded = it }
        ) {
            OutlinedTextField(
                value = selectedLabel,
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = tokenExpanded) },
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor()
                    .testTag("token_selector"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Primary,
                    unfocusedBorderColor = OnBackground.copy(alpha = 0.3f),
                    focusedTextColor = OnBackground,
                    unfocusedTextColor = OnBackground
                ),
                shape = MaterialTheme.shapes.medium
            )
            ExposedDropdownMenu(
                expanded = tokenExpanded,
                onDismissRequest = { tokenExpanded = false }
            ) {
                // Native token option
                DropdownMenuItem(
                    text = { Text("${state.selectedChain.symbol} (Native)") },
                    onClick = {
                        viewModel.selectToken(null)
                        tokenExpanded = false
                    }
                )
                // ERC-20 tokens
                state.availableTokens
                    .filter { !it.isNativeToken }
                    .forEach { token ->
                        DropdownMenuItem(
                            text = { Text("${token.symbol} (${token.balanceFormatted})") },
                            onClick = {
                                viewModel.selectToken(token)
                                tokenExpanded = false
                            }
                        )
                    }
            }
        }
    }

    // To Address
    OutlinedTextField(
        value = state.toAddress,
        onValueChange = { viewModel.updateAddress(it) },
        label = { Text("To Address", color = TextSecondary) },
        placeholder = { Text("Enter recipient address", color = TextMuted) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("to_address_input"),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = if (state.toAddress.isNotEmpty() && !state.isAddressValid) Error else Primary,
            unfocusedBorderColor = OnBackground.copy(alpha = 0.3f),
            focusedTextColor = OnBackground,
            unfocusedTextColor = OnBackground,
            cursorColor = Primary
        ),
        shape = MaterialTheme.shapes.medium,
        singleLine = true,
        isError = state.toAddress.isNotEmpty() && !state.isAddressValid
    )

    if (state.toAddress.isNotEmpty() && !state.isAddressValid) {
        Text(
            text = "Invalid ${state.selectedChain.symbol} address",
            color = Error,
            fontSize = 12.sp
        )
    }

    // Amount
    val amountSymbol = state.selectedToken?.symbol ?: state.selectedChain.symbol
    OutlinedTextField(
        value = state.amount,
        onValueChange = { viewModel.updateAmount(it) },
        label = { Text("Amount ($amountSymbol)", color = TextSecondary) },
        placeholder = { Text("0.00", color = TextMuted) },
        modifier = Modifier
            .fillMaxWidth()
            .testTag("amount_input"),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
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

    // Fee estimate preview
    if (state.feeEstimate != null) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fee_card"),
            colors = CardDefaults.cardColors(containerColor = Surface),
            shape = MaterialTheme.shapes.medium
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Estimated Fee",
                    fontSize = 13.sp,
                    color = TextSecondary
                )
                Text(
                    text = "${state.feeEstimate!!.estimatedFee} ${state.feeEstimate!!.feeUnit}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OnSurface
                )
            }
        }
    }

    if (state.error != null) {
        Text(
            text = state.error!!,
            color = Error,
            fontSize = 12.sp,
            modifier = Modifier.testTag("send_error")
        )
    }

    Spacer(modifier = Modifier.height(8.dp))

    PrimaryButton(
        text = "Review Transaction",
        onClick = {
            viewModel.estimateFee()
            viewModel.proceedToConfirm()
        },
        enabled = state.isAddressValid && state.amount.isNotBlank(),
        modifier = Modifier.testTag("review_button")
    )

    Spacer(modifier = Modifier.height(24.dp))
}

@Composable
private fun SendConfirmStep(
    viewModel: TransactionFlowViewModel,
    state: com.cryptx.cryptx.di.viewmodel.SendFlowState
) {
    Spacer(modifier = Modifier.height(8.dp))

    // Transaction summary card
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("confirm_card"),
        colors = CardDefaults.cardColors(containerColor = Surface),
        shape = MaterialTheme.shapes.large
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            SummaryRow("Network", state.selectedChain.chainName)
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = Zinc700
            )
            if (state.selectedToken != null && state.selectedToken.contractAddress != null) {
                SummaryRow("Token", "${state.selectedToken.symbol} (ERC-20)")
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = Zinc700
                )
            }
            SummaryRow("To", state.toAddress.take(20) + "..." + state.toAddress.takeLast(8))
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 12.dp),
                color = Zinc700
            )
            val confirmSymbol = state.selectedToken?.symbol ?: state.selectedChain.symbol
            SummaryRow("Amount", "${state.amount} $confirmSymbol")
            if (state.feeEstimate != null) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 12.dp),
                    color = Zinc700
                )
                SummaryRow("Fee", "${state.feeEstimate!!.estimatedFee} ${state.feeEstimate!!.feeUnit}")
            }
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    // PIN input
    OutlinedTextField(
        value = state.pin,
        onValueChange = { viewModel.updatePin(it) },
        label = { Text("Enter PIN to Confirm", color = TextSecondary) },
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

    if (state.error != null) {
        Text(
            text = state.error!!,
            color = Error,
            fontSize = 12.sp
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    PrimaryButton(
        text = "Confirm & Send",
        onClick = { viewModel.send() },
        enabled = state.pin.length >= 4,
        modifier = Modifier.testTag("confirm_send_button")
    )

    Spacer(modifier = Modifier.height(8.dp))

    SecondaryButton(
        text = "Cancel",
        onClick = { viewModel.goBack() },
        modifier = Modifier.testTag("cancel_button")
    )

    Spacer(modifier = Modifier.height(24.dp))
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 13.sp, color = TextSecondary)
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = OnSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

@Composable
private fun SendingStep() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 64.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = Primary, modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Signing & broadcasting transaction...",
                fontSize = 14.sp,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun SendSuccessStep(txHash: String?, onDone: () -> Unit) {
    Spacer(modifier = Modifier.height(32.dp))

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("success_card"),
        colors = CardDefaults.cardColors(containerColor = Success.copy(alpha = 0.1f)),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Transaction Sent!",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Success,
                modifier = Modifier.testTag("success_text")
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (txHash != null) {
                Text(
                    text = "TX: ${txHash.take(16)}...${txHash.takeLast(8)}",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    Spacer(modifier = Modifier.height(24.dp))

    PrimaryButton(
        text = "Done",
        onClick = onDone,
        modifier = Modifier.testTag("done_button")
    )
}

@Composable
private fun SendErrorStep(error: String?, viewModel: TransactionFlowViewModel) {
    Spacer(modifier = Modifier.height(32.dp))

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Error.copy(alpha = 0.1f)),
        shape = MaterialTheme.shapes.large
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Transaction Failed",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Error
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = error ?: "Unknown error",
                fontSize = 13.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("error_text")
            )
        }
    }

    Spacer(modifier = Modifier.height(24.dp))

    PrimaryButton(
        text = "Try Again",
        onClick = { viewModel.goBack() },
        modifier = Modifier.testTag("retry_button")
    )
}
