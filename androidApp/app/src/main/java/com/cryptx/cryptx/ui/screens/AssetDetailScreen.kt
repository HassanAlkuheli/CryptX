package com.cryptx.cryptx.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cryptx.cryptx.data.blockchain.PortfolioAsset
import com.cryptx.cryptx.di.viewmodel.WalletViewModel
import com.cryptx.cryptx.ui.components.CryptoIcon
import com.cryptx.cryptx.ui.components.formatCurrency
import com.cryptx.cryptx.ui.components.ScreenHeader
import com.cryptx.cryptx.ui.theme.*

@Composable
fun AssetDetailScreen(
    chainName: String,
    identifier: String,
    walletViewModel: WalletViewModel,
    onBackClick: () -> Unit,
    onSendClick: () -> Unit = {},
    onReceiveClick: () -> Unit = {}
) {
    val portfolioState by walletViewModel.state.collectAsState()
    // Find asset by chain + contract address (ERC-20) or chain + symbol (native)
    val asset = portfolioState.assets.find { a ->
        a.chain.name == chainName && (a.contractAddress == identifier || (a.isNativeToken && a.symbol == identifier))
    } ?: portfolioState.assets.find { it.symbol == identifier }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = asset?.name ?: identifier,
            onBackClick = onBackClick
        )

        if (asset == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text("Asset not found", color = TextMuted, fontSize = 14.sp)
            }
            return@Column
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            // Asset header card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 20.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .then(
                            Modifier.let {
                                it // gradient bg
                            }
                        )
                        .padding(24.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CryptoIcon(symbol = asset.symbol, modifier = Modifier.size(56.dp))
                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = formatCurrency(asset.usdValue),
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = OnBackground
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        val isPositive = asset.change24h >= 0
                        Text(
                            text = "${if (isPositive) "+" else ""}${String.format("%.2f", asset.change24h)}% (24h)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isPositive) Positive else Negative
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        // Action buttons
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Button(
                                onClick = onSendClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Primary)
                            ) {
                                Icon(
                                    Icons.Filled.CallMade,
                                    contentDescription = "Send",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Send", fontWeight = FontWeight.SemiBold)
                            }

                            OutlinedButton(
                                onClick = onReceiveClick,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Primary)
                            ) {
                                Icon(
                                    Icons.Filled.CallReceived,
                                    contentDescription = "Receive",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Receive", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            // Details card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    DetailRow("Balance", "${asset.balanceFormatted} ${asset.symbol}")
                    HorizontalDivider(
                        color = OnSurface.copy(alpha = 0.06f),
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                    DetailRow("Price", formatCurrency(asset.usdPrice))
                    HorizontalDivider(
                        color = OnSurface.copy(alpha = 0.06f),
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                    DetailRow("Value", formatCurrency(asset.usdValue))
                    HorizontalDivider(
                        color = OnSurface.copy(alpha = 0.06f),
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                    DetailRow("Network", asset.chain.chainName)
                    HorizontalDivider(
                        color = OnSurface.copy(alpha = 0.06f),
                        modifier = Modifier.padding(vertical = 10.dp)
                    )
                    val contractAddr = asset.contractAddress
                    if (!asset.isNativeToken && contractAddr != null) {
                        DetailRow("Type", "ERC-20 Token")
                        HorizontalDivider(
                            color = OnSurface.copy(alpha = 0.06f),
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                        DetailRow(
                            "Contract",
                            contractAddr.take(10) + "..." + contractAddr.takeLast(6)
                        )
                        HorizontalDivider(
                            color = OnSurface.copy(alpha = 0.06f),
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                    DetailRow(
                        "Address",
                        asset.address.take(8) + "..." + asset.address.takeLast(6)
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            color = TextSecondary
        )
        Text(
            text = value,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = OnSurface
        )
    }
}
