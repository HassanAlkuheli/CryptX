import SwiftUI
import CryptXShared

// MARK: - AppRoute

enum AppRoute: Hashable {
    case landing
    case createWallet
    case importWallet
    case dashboard
    case send
    case receive
    case settings
    case security
    case profile
}

// MARK: - ContentView

struct ContentView: View {
    @EnvironmentObject var walletVM: WalletViewModelWrapper
    @EnvironmentObject var profileVM: ProfileViewModelWrapper
    @EnvironmentObject var sendVM: SendTransactionViewModelWrapper
    @EnvironmentObject var setupVM: WalletSetupViewModel
    @EnvironmentObject var txFlowVM: TransactionFlowViewModel
    @EnvironmentObject var receiveVM: ReceiveViewModel

    @Environment(\.scenePhase) private var scenePhase
    @State private var path = NavigationPath()
    @State private var selectedTab: NavItem = .home
    @State private var showBlurOverlay = false

    private var showBottomNav: Bool {
        // Show bottom nav only when on dashboard-level screens
        path.isEmpty == false || selectedTab != .home ? false : false
        // Always show when path is empty (at dashboard)
    }

    var body: some View {
        ZStack {
            NavigationStack(path: $path) {
                // Root is landing or dashboard depending on wallet state
                rootView
                    .navigationDestination(for: AppRoute.self) { route in
                        routeView(for: route)
                    }
            }
            .preferredColorScheme(.dark)

            // ── Security: blur overlay when app goes to background ──
            if showBlurOverlay {
                Color.black
                    .ignoresSafeArea()
                    .overlay(
                        VisualEffectBlur(blurStyle: .dark)
                            .ignoresSafeArea()
                    )
                    .overlay(
                        VStack(spacing: 12) {
                            Image(systemName: "lock.shield.fill")
                                .font(.system(size: 48))
                                .foregroundColor(Theme.primary)
                            Text("CryptX")
                                .font(.system(size: 24, weight: .bold))
                                .foregroundColor(Theme.onBackground)
                        }
                    )
                    .transition(.opacity)
                    .zIndex(999)
            }
        }
        .animation(.easeInOut(duration: 0.2), value: showBlurOverlay)
        .onChange(of: scenePhase) { newPhase in
            switch newPhase {
            case .active:
                showBlurOverlay = false
            case .inactive, .background:
                showBlurOverlay = true
            @unknown default:
                break
            }
        }
    }

    // MARK: - Root

    @ViewBuilder
    private var rootView: some View {
        PatternBackground {
            VStack(spacing: 0) {
                // Main content area
                Group {
                    switch selectedTab {
                    case .home:
                        DashboardScreen(
                            onProfileClick: { path.append(AppRoute.profile) },
                            onSendClick: { path.append(AppRoute.send) },
                            onReceiveClick: { path.append(AppRoute.receive) },
                            onSettingsClick: { path.append(AppRoute.settings) }
                        )
                    case .charts:
                        Text("Charts")
                            .font(.system(size: 20, weight: .bold))
                            .foregroundColor(Theme.onBackground)
                    case .transaction:
                        // Tap transaction button opens send flow
                        DashboardScreen(
                            onProfileClick: { path.append(AppRoute.profile) },
                            onSendClick: { path.append(AppRoute.send) },
                            onReceiveClick: { path.append(AppRoute.receive) },
                            onSettingsClick: { path.append(AppRoute.settings) }
                        )
                        .onAppear { path.append(AppRoute.send) }
                    case .settings:
                        DashboardScreen(
                            onProfileClick: { path.append(AppRoute.profile) },
                            onSendClick: { path.append(AppRoute.send) },
                            onReceiveClick: { path.append(AppRoute.receive) },
                            onSettingsClick: { path.append(AppRoute.settings) }
                        )
                        .onAppear { path.append(AppRoute.settings) }
                    case .profile:
                        DashboardScreen(
                            onProfileClick: { path.append(AppRoute.profile) },
                            onSendClick: { path.append(AppRoute.send) },
                            onReceiveClick: { path.append(AppRoute.receive) },
                            onSettingsClick: { path.append(AppRoute.settings) }
                        )
                        .onAppear { path.append(AppRoute.profile) }
                    }
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)

                // Bottom Nav
                BottomNavBar(
                    selectedItem: selectedTab,
                    onItemSelected: { item in
                        if item == selectedTab {
                            // Reset to root
                            path = NavigationPath()
                        } else {
                            path = NavigationPath()
                            selectedTab = item
                        }
                    }
                )
            }
        }
        .navigationBarHidden(true)
    }

    // MARK: - Route Views

    @ViewBuilder
    private func routeView(for route: AppRoute) -> some View {
        PatternBackground {
            switch route {
            case .landing:
                LandingScreen(
                    onCreateWallet: { path.append(AppRoute.createWallet) },
                    onImportWallet: { path.append(AppRoute.importWallet) }
                )

            case .createWallet:
                CreateWalletScreen(
                    onWalletCreated: {
                        path = NavigationPath()
                        selectedTab = .home
                    },
                    onBack: { path.removeLast() }
                )

            case .importWallet:
                ImportWalletScreen(
                    onWalletImported: {
                        path = NavigationPath()
                        selectedTab = .home
                    },
                    onBack: { path.removeLast() }
                )

            case .dashboard:
                DashboardScreen(
                    onProfileClick: { path.append(AppRoute.profile) },
                    onSendClick: { path.append(AppRoute.send) },
                    onReceiveClick: { path.append(AppRoute.receive) },
                    onSettingsClick: { path.append(AppRoute.settings) }
                )

            case .send:
                SendScreen(
                    onBack: { path.removeLast() },
                    onSuccess: {
                        path = NavigationPath()
                        selectedTab = .home
                    }
                )

            case .receive:
                ReceiveScreen(onBack: { path.removeLast() })

            case .settings:
                SettingsScreen(
                    onSecurityClick: { path.append(AppRoute.security) },
                    onBack: { path.removeLast() }
                )

            case .security:
                SecurityScreen(onBack: { path.removeLast() })

            case .profile:
                SettingsScreen(
                    onSecurityClick: { path.append(AppRoute.security) },
                    onBack: { path.removeLast() }
                )
            }
        }
        .navigationBarHidden(true)
    }
}

// MARK: - Visual Effect Blur (Screenshot Prevention)

/// UIKit-backed blur view for screenshot/app-switcher protection
struct VisualEffectBlur: UIViewRepresentable {
    var blurStyle: UIBlurEffect.Style

    func makeUIView(context: Context) -> UIVisualEffectView {
        UIVisualEffectView(effect: UIBlurEffect(style: blurStyle))
    }

    func updateUIView(_ uiView: UIVisualEffectView, context: Context) {
        uiView.effect = UIBlurEffect(style: blurStyle)
    }
}
