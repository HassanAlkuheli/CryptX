package com.cryptx.cryptx.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CallMade
import androidx.compose.material.icons.filled.CallReceived
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cryptx.cryptx.ui.theme.*
import java.text.NumberFormat
import java.util.Locale

@Composable
fun BalanceCard(
    balance: Double,
    percentageChange: Double,
    hideBalance: Boolean = false,
    onToggleHide: (() -> Unit)? = null,
    onSendClick: (() -> Unit)? = null,
    onReceiveClick: (() -> Unit)? = null,
    onConnectClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    GlassCardAccent(
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp)
        ) {
            // Top row: label + eye toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Balance",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextSecondary
                )

                if (onToggleHide != null) {
                    IconButton(
                        onClick = onToggleHide,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (hideBalance) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (hideBalance) "Show balance" else "Hide balance",
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Large balance
            Text(
                text = if (hideBalance) "••••••" else formatCurrency(balance),
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                color = OnBackground,
                letterSpacing = (-1).sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            // P&L chip
            if (!hideBalance) {
                val pnlDollar = balance * percentageChange / 100.0
                val isPositive = percentageChange >= 0
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PercentageChip(percentage = percentageChange)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${if (isPositive) "+" else ""}${formatCurrency(pnlDollar)}",
                        fontSize = 12.sp,
                        color = if (isPositive) Positive else Negative
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Action buttons row: Send, Receive, Swap
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                ActionCircleButton(
                    icon = Icons.Filled.CallMade,
                    label = "Send",
                    onClick = { onSendClick?.invoke() }
                )
                ActionCircleButton(
                    icon = Icons.Filled.CallReceived,
                    label = "Receive",
                    onClick = { onReceiveClick?.invoke() }
                )
                ActionCircleButton(
                    icon = Icons.Filled.Link,
                    label = "Connect",
                    onClick = { onConnectClick?.invoke() }
                )
            }
        }
    }
}

@Composable
private fun ActionCircleButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(GlassSurface)
                .border(width = 1.dp, color = GlassBorderLight, shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = OnBackground,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 11.sp,
            color = TextSecondary
        )
    }
}

@Composable
fun PercentageChip(
    percentage: Double,
    modifier: Modifier = Modifier
) {
    val isPositive = percentage >= 0
    val backgroundColor = if (isPositive) Positive.copy(alpha = 0.15f) else Negative.copy(alpha = 0.15f)
    val textColor = if (isPositive) Positive else Negative
    val prefix = if (isPositive) "↑" else "↓"

    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .background(backgroundColor)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(
            text = "$prefix${String.format("%.1f", kotlin.math.abs(percentage))}%",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}

fun formatCurrency(amount: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale.US)
    return formatter.format(amount)
}
