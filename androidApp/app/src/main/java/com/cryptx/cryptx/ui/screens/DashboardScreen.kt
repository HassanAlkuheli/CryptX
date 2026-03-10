package com.cryptx.cryptx.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cryptx.cryptx.ui.components.*
import com.cryptx.cryptx.ui.theme.*
import com.cryptx.cryptx.di.viewmodel.WalletViewModel

@Composable
fun DashboardScreen(
    viewModel: WalletViewModel,
    onProfileClick: () -> Unit,
    onSendClick: () -> Unit,
    onReceiveClick: () -> Unit = {},
    onConnectClick: () -> Unit = {},
    onSettingsClick: () -> Unit = onProfileClick,
    onAssetClick: (chain: String, symbol: String) -> Unit = { _, _ -> }
) {
    val portfolioState by viewModel.state.collectAsState()

    // Auto-load wallet data
    LaunchedEffect(Unit) { viewModel.loadWallet() }

    // Hide-balance toggle
    var hideBalance by remember { mutableStateOf(false) }

    // Sort state
    var sortHighestFirst by remember { mutableStateOf(true) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 80.dp)
            ) {
                // Header
                item {
                    DashboardHeader(
                        walletName = portfolioState.walletName,
                        onSettingsClick = onSettingsClick
                    )
                }

                // Balance Card
                item {
                    BalanceCard(
                        balance = portfolioState.totalBalance,
                        percentageChange = portfolioState.totalChange24h,
                        hideBalance = hideBalance,
                        onToggleHide = { hideBalance = !hideBalance },
                        onSendClick = onSendClick,
                        onReceiveClick = onReceiveClick,
                        onConnectClick = onConnectClick,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }

                // Loading / Error states
                if (portfolioState.isLoading) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = Primary,
                                modifier = Modifier.size(32.dp),
                                strokeWidth = 3.dp
                            )
                        }
                    }
                }

                portfolioState.error?.let { error ->
                    item {
                        Text(
                            text = error,
                            color = Error,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 20.dp)
                        )
                    }
                }

                // Holdings header with sort
                if (portfolioState.assets.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Holdings",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = OnBackground
                            )

                            TextButton(onClick = { sortHighestFirst = !sortHighestFirst }) {
                                Icon(
                                    imageVector = if (sortHighestFirst) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                                    contentDescription = null,
                                    tint = Primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (sortHighestFirst) "Highest" else "Lowest",
                                    color = Primary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }

                // Asset list from real PortfolioState
                val assets = portfolioState.assets.map { asset ->
                    AssetItemData(
                        symbol = asset.symbol,
                        name = asset.name,
                        quantity = asset.balanceFormatted.toDoubleOrNull() ?: 0.0,
                        value = asset.usdValue,
                        change = asset.change24h,
                        pricePerUnit = asset.usdPrice
                    )
                }

                val sortedAssets = if (sortHighestFirst) {
                    assets.sortedByDescending { it.value }
                } else {
                    assets.sortedBy { it.value }
                }

                // Pair sorted assets with original portfolio data for navigation
                val portfolioAssets = portfolioState.assets
                items(sortedAssets) { asset ->
                    // Find matching portfolio asset for chain/contractAddress
                    val pa = portfolioAssets.find {
                        it.symbol == asset.symbol && it.name == asset.name
                    }
                    val chain = pa?.chain?.name ?: ""
                    val identifier = pa?.contractAddress ?: pa?.symbol ?: asset.symbol
                    AssetItem(
                        asset = asset,
                        onClick = { onAssetClick(chain, identifier) },
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                    )
                }

                // Empty state
                if (!portfolioState.isLoading && portfolioState.assets.isEmpty() && portfolioState.error == null) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (portfolioState.hasWallet) "No assets found" else "Create a wallet to get started",
                                color = TextMuted,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}
