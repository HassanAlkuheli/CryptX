package com.cryptx.cryptx.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cryptx.cryptx.core.config.Chain
import com.cryptx.cryptx.di.viewmodel.ReceiveViewModel
import com.cryptx.cryptx.ui.components.PrimaryButton
import com.cryptx.cryptx.ui.components.ScreenHeader
import com.cryptx.cryptx.ui.components.SecondaryButton
import com.cryptx.cryptx.ui.theme.*
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter

/**
 * Generate a QR code bitmap from a string using ZXing.
 */
private fun generateQrBitmap(content: String, size: Int = 512): Bitmap {
    val writer = QRCodeWriter()
    val bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, size, size)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
    for (x in 0 until size) {
        for (y in 0 until size) {
            bitmap.setPixel(x, y, if (bitMatrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        }
    }
    return bitmap
}

private val supportedChains = listOf(
    Chain.ETHEREUM,
    Chain.BITCOIN,
    Chain.SOLANA,
    Chain.POLYGON,
    Chain.BNB_CHAIN
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiveScreen(
    viewModel: ReceiveViewModel,
    onBackClick: () -> Unit,
    initialChain: String? = null
) {
    val state by viewModel.state.collectAsState()
    val clipboardManager = LocalClipboardManager.current
    var copiedToast by remember { mutableStateOf(false) }

    // Load on first composition
    LaunchedEffect(Unit) {
        if (initialChain != null) {
            val chain = try { Chain.valueOf(initialChain) } catch (_: Exception) { Chain.ETHEREUM }
            viewModel.selectChain(chain)
        } else {
            viewModel.loadAddress(Chain.ETHEREUM)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("receive_screen")
    ) {
        ScreenHeader(
            title = "Receive",
            onBackClick = onBackClick
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Chain selector chips
            Text(
                text = "Select Network",
                fontSize = 14.sp,
                color = TextSecondary,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                supportedChains.forEach { chain ->
                    FilterChip(
                        selected = state.selectedChain == chain,
                        onClick = { viewModel.selectChain(chain) },
                        label = {
                            Text(
                                text = chain.symbol,
                                fontSize = 12.sp
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Primary,
                            selectedLabelColor = OnPrimary
                        ),
                        modifier = Modifier.testTag("chain_chip_${chain.name}")
                    )
                }
            }

            if (state.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Primary)
                }
            } else if (state.error != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = Error.copy(alpha = 0.1f)),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = state.error ?: "Error",
                        color = Error,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp),
                        textAlign = TextAlign.Center
                    )
                }
            } else if (state.addressInfo != null) {
                val info = state.addressInfo!!

                // QR Code
                Card(
                    modifier = Modifier
                        .size(240.dp)
                        .testTag("qr_code_card"),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = MaterialTheme.shapes.large
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        val qrBitmap = remember(info.qrContent) {
                            generateQrBitmap(info.qrContent)
                        }
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "QR Code for ${info.chain.chainName}",
                            modifier = Modifier
                                .size(200.dp)
                                .testTag("qr_image")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Chain name
                Text(
                    text = info.chain.chainName,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnBackground
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Address
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("address_card"),
                    colors = CardDefaults.cardColors(containerColor = Surface),
                    shape = MaterialTheme.shapes.large
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Your ${info.chain.symbol} Address",
                            fontSize = 12.sp,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = info.address,
                            fontSize = 14.sp,
                            color = OnSurface,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("address_text")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Copy button
                PrimaryButton(
                    text = if (copiedToast) "Copied!" else "Copy Address",
                    onClick = {
                        clipboardManager.setText(AnnotatedString(info.address))
                        copiedToast = true
                    },
                    modifier = Modifier.testTag("copy_button")
                )

                // Reset toast after delay
                LaunchedEffect(copiedToast) {
                    if (copiedToast) {
                        kotlinx.coroutines.delay(2000)
                        copiedToast = false
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Derivation path info
                Text(
                    text = "Derivation: ${info.derivationPath}",
                    fontSize = 11.sp,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
