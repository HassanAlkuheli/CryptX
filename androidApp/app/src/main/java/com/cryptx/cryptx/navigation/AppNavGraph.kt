package com.cryptx.cryptx.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.cryptx.cryptx.di.viewmodel.*
import com.cryptx.cryptx.ui.screens.*

/**
 * Central navigation graph for the app.
 * All screen routes are defined here with Hilt ViewModel injection.
 */
@Composable
fun AppNavGraph(
    navController: NavHostController,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = Routes.LANDING,
        modifier = modifier
    ) {
        // ── Landing ────────────────────────────────────────────────────
        composable(Routes.LANDING) {
            LandingScreen(
                onGetStarted = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LANDING) { inclusive = true }
                    }
                },
                onCreateWallet = {
                    navController.navigate(Routes.CREATE_WALLET)
                },
                onImportWallet = {
                    navController.navigate(Routes.IMPORT_WALLET)
                }
            )
        }

        // ── Home / Dashboard ───────────────────────────────────────────
        composable(Routes.HOME) {
            val viewModel: WalletViewModel = hiltViewModel()
            DashboardScreen(
                viewModel = viewModel,
                onProfileClick = { navController.navigate(Routes.PROFILE) },
                onSendClick = { navController.navigate(Routes.SEND) },
                onReceiveClick = { navController.navigate(Routes.RECEIVE) },
                onConnectClick = { navController.navigate(Routes.WALLET_CONNECT) },
                onSettingsClick = { navController.navigate(Routes.SETTINGS) },
                onAssetClick = { chain, identifier ->
                    navController.navigate(Routes.assetDetail(chain, identifier))
                }
            )
        }

        // ── Send (optional chain argument) ─────────────────────────────
        composable(Routes.SEND) {
            val viewModel: TransactionFlowViewModel = hiltViewModel()
            SendScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() },
                onSuccess = {
                    navController.popBackStack(Routes.HOME, inclusive = false)
                }
            )
        }

        composable(
            route = Routes.SEND_CHAIN,
            arguments = listOf(navArgument("chain") { type = NavType.StringType })
        ) { backStackEntry ->
            val chain = backStackEntry.arguments?.getString("chain") ?: "ETHEREUM"
            val viewModel: TransactionFlowViewModel = hiltViewModel()
            SendScreen(
                viewModel = viewModel,
                initialChain = chain,
                onBackClick = { navController.popBackStack() },
                onSuccess = {
                    navController.popBackStack(Routes.HOME, inclusive = false)
                }
            )
        }

        // ── Receive (optional chain argument) ──────────────────────────
        composable(Routes.RECEIVE) {
            val viewModel: ReceiveViewModel = hiltViewModel()
            ReceiveScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.RECEIVE_CHAIN,
            arguments = listOf(navArgument("chain") { type = NavType.StringType })
        ) { backStackEntry ->
            val chain = backStackEntry.arguments?.getString("chain") ?: "ETHEREUM"
            val viewModel: ReceiveViewModel = hiltViewModel()
            ReceiveScreen(
                viewModel = viewModel,
                initialChain = chain,
                onBackClick = { navController.popBackStack() }
            )
        }

        // ── Create Wallet ──────────────────────────────────────────────
        composable(Routes.CREATE_WALLET) {
            val viewModel: WalletSetupViewModel = hiltViewModel()
            CreateWalletScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() },
                onWalletCreated = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LANDING) { inclusive = true }
                    }
                }
            )
        }

        // ── Import Wallet ──────────────────────────────────────────────
        composable(Routes.IMPORT_WALLET) {
            val viewModel: WalletSetupViewModel = hiltViewModel()
            ImportWalletScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() },
                onWalletImported = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.LANDING) { inclusive = true }
                    }
                }
            )
        }

        // ── Security ───────────────────────────────────────────────────
        composable(Routes.SECURITY) {
            val viewModel: SecurityViewModel = hiltViewModel()
            SecurityScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() }
            )
        }

        // ── Settings ───────────────────────────────────────────────────
        composable(Routes.SETTINGS) {
            val viewModel: SettingsViewModel = hiltViewModel()
            SettingsScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() },
                onSecurityClick = { navController.navigate(Routes.SECURITY) }
            )
        }

        // ── Profile ────────────────────────────────────────────────────
        composable(Routes.PROFILE) {
            val viewModel: ProfileViewModel = hiltViewModel()
            ProfileScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() },
                onSignOut = {
                    navController.navigate(Routes.LANDING) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        // ── Charts / Market ────────────────────────────────────────────
        composable(Routes.CHARTS) {
            val viewModel: MarketViewModel = hiltViewModel()
            MarketScreen(viewModel = viewModel)
        }

        // ── Transaction History ────────────────────────────────────────
        composable(Routes.TX_HISTORY) {
            val viewModel: TxHistoryViewModel = hiltViewModel()
            TxHistoryScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() }
            )
        }

        // ── Asset Detail ───────────────────────────────────────────────
        composable(
            route = Routes.ASSET_DETAIL,
            arguments = listOf(
                navArgument("chain") { type = NavType.StringType },
                navArgument("identifier") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val chain = backStackEntry.arguments?.getString("chain") ?: ""
            val identifier = backStackEntry.arguments?.getString("identifier") ?: ""
            val walletViewModel: WalletViewModel = hiltViewModel()
            AssetDetailScreen(
                chainName = chain,
                identifier = identifier,
                walletViewModel = walletViewModel,
                onBackClick = { navController.popBackStack() },
                onSendClick = { navController.navigate(Routes.sendWithChain(chain)) },
                onReceiveClick = { navController.navigate(Routes.receiveWithChain(chain)) }
            )
        }

        // ── WalletConnect ──────────────────────────────────────────────
        composable(Routes.WALLET_CONNECT) {
            val viewModel: WalletConnectViewModel = hiltViewModel()
            WalletConnectScreen(
                viewModel = viewModel,
                onBackClick = { navController.popBackStack() },
                onScanClick = { navController.navigate(Routes.QR_SCAN) }
            )
        }

        // ── QR Scanner ─────────────────────────────────────────────────
        composable(Routes.QR_SCAN) {
            val wcViewModel: WalletConnectViewModel = hiltViewModel()
            QRScannerScreen(
                onBackClick = { navController.popBackStack() },
                onScanned = { uri ->
                    wcViewModel.onQrScanned(uri)
                    navController.popBackStack()
                }
            )
        }
    }
}
