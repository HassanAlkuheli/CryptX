package com.cryptx.cryptx.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cryptx.cryptx.ui.components.ScreenHeader
import com.cryptx.cryptx.ui.theme.*

@Composable
fun SettingsScreen(
    onBackClick: () -> Unit,
    onSecurityClick: () -> Unit = {}
) {
    var isDarkMode by remember { mutableStateOf(true) }
    var notificationsEnabled by remember { mutableStateOf(true) }
    var selectedCurrency by remember { mutableStateOf("USD") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen")
    ) {
        ScreenHeader(
            title = "Settings",
            onBackClick = onBackClick
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            // Section: General
            Text(
                text = "GENERAL",
                fontSize = 12.sp,
                color = TextMuted,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            SettingsItem(
                icon = Icons.Filled.AttachMoney,
                title = "Display Currency",
                value = selectedCurrency,
                onClick = {
                    selectedCurrency = when (selectedCurrency) {
                        "USD" -> "EUR"
                        "EUR" -> "GBP"
                        else -> "USD"
                    }
                },
                testTag = "currency_setting"
            )

            SettingsToggleItem(
                icon = Icons.Filled.DarkMode,
                title = "Dark Mode",
                checked = isDarkMode,
                onCheckedChange = { isDarkMode = it },
                testTag = "dark_mode_toggle"
            )

            SettingsToggleItem(
                icon = Icons.Filled.Notifications,
                title = "Notifications",
                checked = notificationsEnabled,
                onCheckedChange = { notificationsEnabled = it },
                testTag = "notifications_toggle"
            )

            HorizontalDivider(color = Zinc700, modifier = Modifier.padding(vertical = 12.dp))

            // Section: Security
            Text(
                text = "SECURITY",
                fontSize = 12.sp,
                color = TextMuted,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            SettingsNavItem(
                icon = Icons.Filled.Security,
                title = "Security Settings",
                description = "PIN, biometric, auto-lock",
                onClick = onSecurityClick,
                testTag = "security_nav"
            )

            HorizontalDivider(color = Zinc700, modifier = Modifier.padding(vertical = 12.dp))

            // Section: About
            Text(
                text = "ABOUT",
                fontSize = 12.sp,
                color = TextMuted,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            SettingsNavItem(
                icon = Icons.Filled.Info,
                title = "About CryptX",
                description = "Version 1.0.0",
                onClick = { },
                testTag = "about_item"
            )

            SettingsNavItem(
                icon = Icons.Filled.Description,
                title = "Terms of Service",
                description = "",
                onClick = { },
                testTag = "tos_item"
            )

            SettingsNavItem(
                icon = Icons.Filled.PrivacyTip,
                title = "Privacy Policy",
                description = "",
                onClick = { },
                testTag = "privacy_item"
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingsItem(
    icon: ImageVector,
    title: String,
    value: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = TextSecondary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            fontSize = 15.sp,
            color = OnBackground,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontSize = 14.sp,
            color = Primary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SettingsToggleItem(
    icon: ImageVector,
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = TextSecondary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = title,
            fontSize = 15.sp,
            color = OnBackground,
            modifier = Modifier.weight(1f)
        )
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
private fun SettingsNavItem(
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
            .padding(vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = TextSecondary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 15.sp,
                color = OnBackground
            )
            if (description.isNotEmpty()) {
                Text(
                    text = description,
                    fontSize = 12.sp,
                    color = TextSecondary
                )
            }
        }
        Icon(
            imageVector = Icons.Filled.KeyboardArrowRight,
            contentDescription = "Navigate",
            tint = TextMuted,
            modifier = Modifier.size(20.dp)
        )
    }
}
