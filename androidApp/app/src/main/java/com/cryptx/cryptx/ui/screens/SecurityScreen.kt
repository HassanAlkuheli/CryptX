package com.cryptx.cryptx.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cryptx.cryptx.di.viewmodel.SecurityViewModel
import com.cryptx.cryptx.ui.components.ScreenHeader
import com.cryptx.cryptx.ui.theme.*

@Composable
fun SecurityScreen(
    viewModel: SecurityViewModel,
    onBackClick: () -> Unit
) {
    val security by viewModel.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("security_screen")
    ) {
        ScreenHeader(
            title = "Security",
            onBackClick = onBackClick
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            // Biometric Authentication
            SecurityToggleItem(
                icon = Icons.Filled.Fingerprint,
                title = "Biometric Authentication",
                description = "Use fingerprint or face to unlock",
                checked = security.biometric,
                onCheckedChange = { viewModel.setBiometric(it) },
                testTag = "biometric_toggle"
            )

            HorizontalDivider(color = Zinc700, modifier = Modifier.padding(vertical = 8.dp))

            // Auto-Lock
            SecurityItem(
                icon = Icons.Filled.Lock,
                title = "Auto-Lock Timer",
                description = "${security.autoLockMinutes} minutes",
                onClick = {
                    val next = when (security.autoLockMinutes) {
                        1 -> 5
                        5 -> 10
                        10 -> 30
                        else -> 1
                    }
                    viewModel.setAutoLockMinutes(next)
                },
                testTag = "auto_lock_item"
            )

            HorizontalDivider(color = Zinc700, modifier = Modifier.padding(vertical = 8.dp))

            // Hide Balances
            SecurityToggleItem(
                icon = Icons.Filled.Visibility,
                title = "Hide Balances",
                description = "Hide balance amounts on dashboard",
                checked = security.hideBalances,
                onCheckedChange = { viewModel.setHideBalances(it) },
                testTag = "hide_balances_toggle"
            )

            HorizontalDivider(color = Zinc700, modifier = Modifier.padding(vertical = 8.dp))

            // Change PIN
            SecurityItem(
                icon = Icons.Filled.Security,
                title = "Change PIN",
                description = "Update your wallet PIN",
                onClick = { /* TODO: Navigate to Change PIN screen */ },
                testTag = "change_pin_item"
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Info card
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Primary.copy(alpha = 0.1f)),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(
                    text = "Your private keys are encrypted with AES-256-GCM and stored in Android Keystore. They never leave this device.",
                    fontSize = 12.sp,
                    color = Primary,
                    modifier = Modifier.padding(16.dp)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SecurityToggleItem(
    icon: ImageVector,
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = Primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = OnBackground
            )
            Text(
                text = description,
                fontSize = 12.sp,
                color = TextSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = OnPrimary,
                checkedTrackColor = Primary,
                uncheckedTrackColor = Zinc700
            )
        )
    }
}

@Composable
private fun SecurityItem(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = Primary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = OnBackground
            )
            Text(
                text = description,
                fontSize = 12.sp,
                color = TextSecondary
            )
        }
    }
}
