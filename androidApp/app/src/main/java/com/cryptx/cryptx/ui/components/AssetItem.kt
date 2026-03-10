package com.cryptx.cryptx.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cryptx.cryptx.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

data class AssetItemData(
    val symbol: String,
    val name: String,
    val quantity: Double,
    val value: Double,
    val change: Double,
    val pricePerUnit: Double = 0.0
)

@Composable
fun AssetItem(
    asset: AssetItemData,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Icon + Name
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                CryptoIcon(symbol = asset.symbol)

                Column {
                    Text(
                        text = asset.name,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OnSurface
                    )
                    Text(
                        text = "${formatQuantity(asset.quantity)} ${asset.symbol}",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                    if (asset.pricePerUnit > 0) {
                        Text(
                            text = formatCurrencyCompact(asset.pricePerUnit),
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                }
            }

            // Right: Value + Change
            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = formatCurrencyCompact(asset.value),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = OnSurface
                )
                val isPositive = asset.change >= 0
                Text(
                    text = "${if (isPositive) "+" else ""}${String.format("%.2f", asset.change)}%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isPositive) Positive else Negative
                )
            }
        }
    }
}

@Composable
fun CryptoIcon(
    symbol: String,
    modifier: Modifier = Modifier
) {
    val backgroundColor = when (symbol) {
        "BTC" -> BitcoinColor
        "ETH" -> EthereumColor
        "SOL" -> SolanaColor
        "MATIC" -> PolygonColor
        "BNB" -> BnbColor
        "USDT" -> UsdtColor
        "USDC" -> UsdcColor
        "DAI" -> DaiColor
        else -> Primary
    }

    Box(
        modifier = modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol.take(1),
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

private fun formatCurrencyCompact(amount: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale.US)
    return formatter.format(amount)
}

private fun formatQuantity(qty: Double): String {
    return if (qty == qty.toLong().toDouble()) {
        String.format("%.0f", qty)
    } else if (qty < 0.001) {
        String.format("%.8f", qty)
    } else {
        String.format("%.4f", qty).trimEnd('0').trimEnd('.')
    }
}
