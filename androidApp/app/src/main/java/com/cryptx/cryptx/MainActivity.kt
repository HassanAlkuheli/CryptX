package com.cryptx.cryptx

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.cryptx.cryptx.core.security.DeviceSecurityChecker
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.cryptx.cryptx.di.viewmodel.SettingsViewModel
import com.cryptx.cryptx.navigation.AppNavGraph
import com.cryptx.cryptx.navigation.Routes
import com.cryptx.cryptx.ui.components.BottomNavBar
import com.cryptx.cryptx.ui.components.NavItem
import com.cryptx.cryptx.ui.theme.CryptoWalletTheme
import com.cryptx.cryptx.ui.theme.PatternBackground
import dagger.hilt.android.AndroidEntryPoint

/**
 * Main activity annotated with @AndroidEntryPoint for Hilt DI.
 * Uses Jetpack Compose Navigation via NavHost/NavController.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // ── Security: prevent screenshots & screen recording ──
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        // ── Security: root detection warning ──
        checkDeviceIntegrity()

        setContent {
            val settingsViewModel: SettingsViewModel = hiltViewModel()
            val settingsState by settingsViewModel.state.collectAsState()
            CryptoWalletTheme(darkTheme = settingsState.darkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    AppScaffold(navController)
                }
            }
        }
    }

    /**
     * Checks if the device is rooted and shows a non-dismissable warning.
     * The user can still use the app but is warned about the risks.
     */
    private fun checkDeviceIntegrity() {
        if (DeviceSecurityChecker.isDeviceCompromised()) {
            val details = DeviceSecurityChecker.compromiseDetails()
            android.app.AlertDialog.Builder(this)
                .setTitle("Security Warning")
                .setMessage(
                    "This device appears to be rooted. " +
                    "Using a crypto wallet on a rooted device poses serious security risks. " +
                    "Your private keys may be exposed to malicious applications.\n\n" +
                    "Details: $details"
                )
                .setPositiveButton("I Understand the Risks") { dialog, _ ->
                    dialog.dismiss()
                }
                .setCancelable(false)
                .show()
        }
    }
}

/**
 * Top-level scaffold with NavHost and BottomNavBar.
 * The bottom bar is hidden on landing, create-wallet, and import-wallet screens.
 */
@Composable
fun AppScaffold(navController: NavHostController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val bottomBarRoutes = setOf(
        Routes.HOME, Routes.CHARTS, Routes.TX_HISTORY,
        Routes.SETTINGS, Routes.PROFILE
    )
    val showBottomNav = currentRoute in bottomBarRoutes

    PatternBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            // Main content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AppNavGraph(navController = navController)
            }

            // Bottom Navigation Bar
            if (showBottomNav) {
                BottomNavBar(
                    selectedItem = when (currentRoute) {
                        Routes.HOME -> NavItem.HOME
                        Routes.CHARTS -> NavItem.CHARTS
                        Routes.TX_HISTORY -> NavItem.TRANSACTION
                        Routes.SETTINGS -> NavItem.SETTINGS
                        Routes.PROFILE -> NavItem.PROFILE
                        else -> NavItem.HOME
                    },
                    onItemSelected = { navItem ->
                        val route = when (navItem) {
                            NavItem.HOME -> Routes.HOME
                            NavItem.CHARTS -> Routes.CHARTS
                            NavItem.TRANSACTION -> Routes.TX_HISTORY
                            NavItem.SETTINGS -> Routes.SETTINGS
                            NavItem.PROFILE -> Routes.PROFILE
                        }
                        // Avoid duplicate navigation
                        if (route != currentRoute) {
                            navController.navigate(route) {
                                popUpTo(Routes.HOME) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    }
}