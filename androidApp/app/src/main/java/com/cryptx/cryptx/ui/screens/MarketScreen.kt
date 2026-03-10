package com.cryptx.cryptx.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cryptx.cryptx.di.viewmodel.MarketViewModel
import com.cryptx.cryptx.di.viewmodel.MarketAsset
import com.cryptx.cryptx.ui.components.CryptoIcon
import com.cryptx.cryptx.ui.components.formatCurrency
import com.cryptx.cryptx.ui.theme.*

@Composable
fun MarketScreen(
    viewModel: MarketViewModel,
    modifier: Modifier = Modifier
) {
    val marketState by viewModel.state.collectAsState()

    LaunchedEffect(Unit) { viewModel.loadMarket() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Title
        Text(
            text = "Market",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = OnBackground,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp)
        )

        when {
            marketState.isLoading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = Primary,
                        modifier = Modifier.size(32.dp),
                        strokeWidth = 3.dp
                    )
                }
            }
            marketState.error != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = marketState.error ?: "Error",
                            color = Error,
                            fontSize = 14.sp,
                            modifier = Modifier.padding(bottom = 16.dp)
                        )
                        TextButton(onClick = { viewModel.refresh() }) {
                            Text("Retry", color = Primary)
                        }
                    }
                }
            }
            else -> {
                // Table header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Token",
                        fontSize = 12.sp,
                        color = TextMuted,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Price",
                        fontSize = 12.sp,
                        color = TextMuted,
                        modifier = Modifier.width(100.dp)
                    )
                    Text(
                        text = "24h",
                        fontSize = 12.sp,
                        color = TextMuted,
                        modifier = Modifier.width(70.dp)
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 80.dp)
                ) {
                    items(marketState.assets) { asset ->
                        MarketAssetRow(asset = asset)
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketAssetRow(asset: MarketAsset) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CryptoIcon(symbol = asset.symbol)
            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = asset.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OnSurface
                )
                Text(
                    text = asset.symbol,
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }

            Text(
                text = formatCurrency(asset.usdPrice),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = OnSurface,
                modifier = Modifier.width(100.dp)
            )

            val isPositive = asset.change24h >= 0
            Surface(
                color = if (isPositive) Positive.copy(alpha = 0.12f) else Negative.copy(alpha = 0.12f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.width(70.dp)
            ) {
                Text(
                    text = "${if (isPositive) "+" else ""}${String.format("%.2f", asset.change24h)}%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isPositive) Positive else Negative,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
