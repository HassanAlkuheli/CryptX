import SwiftUI
import CryptXShared

struct SettingsScreen: View {
    @EnvironmentObject var profileVM: ProfileViewModelWrapper
    let onSecurityClick: () -> Void
    let onBack: () -> Void

    @State private var selectedNetwork: String = "Mainnet"
    @State private var notificationsEnabled = true

    var body: some View {
        VStack(spacing: 0) {
            ScreenHeader(title: "Settings", onBackClick: onBack)

            ScrollView {
                VStack(spacing: 16) {
                    // Profile section
                    SettingsCard {
                        HStack(spacing: 14) {
                            ZStack {
                                Circle()
                                    .fill(Theme.primary.opacity(0.2))
                                    .frame(width: 56, height: 56)
                                Text(String(profileVM.state.profile?.name.prefix(1) ?? "U").uppercased())
                                    .font(.system(size: 22, weight: .bold))
                                    .foregroundColor(Theme.primary)
                            }

                            VStack(alignment: .leading, spacing: 4) {
                                Text(profileVM.state.profile?.name ?? "User")
                                    .font(.system(size: 18, weight: .bold))
                                    .foregroundColor(Theme.onBackground)
                                Text("Manage your profile")
                                    .font(.system(size: 13))
                                    .foregroundColor(Theme.textSecondary)
                            }

                            Spacer()
                        }
                    }

                    // Network
                    SettingsCard {
                        VStack(spacing: 12) {
                            HStack {
                                SettingsIcon(systemName: "network", color: Theme.accent)

                                Text("Network")
                                    .font(.system(size: 15, weight: .semibold))
                                    .foregroundColor(Theme.onBackground)

                                Spacer()
                            }

                            Picker("", selection: $selectedNetwork) {
                                Text("Mainnet").tag("Mainnet")
                                Text("Testnet").tag("Testnet")
                            }
                            .pickerStyle(.segmented)
                        }
                    }

                    // Security
                    SettingsCard {
                        Button(action: onSecurityClick) {
                            HStack {
                                SettingsIcon(systemName: "lock.shield.fill", color: Theme.primary)

                                VStack(alignment: .leading, spacing: 2) {
                                    Text("Security")
                                        .font(.system(size: 15, weight: .semibold))
                                        .foregroundColor(Theme.onBackground)
                                    Text("PIN, biometrics & backup")
                                        .font(.system(size: 12))
                                        .foregroundColor(Theme.textSecondary)
                                }

                                Spacer()

                                Image(systemName: "chevron.right")
                                    .foregroundColor(Theme.textMuted)
                            }
                        }
                    }

                    // Notifications
                    SettingsCard {
                        HStack {
                            SettingsIcon(systemName: "bell.fill", color: Theme.secondary)

                            Text("Notifications")
                                .font(.system(size: 15, weight: .semibold))
                                .foregroundColor(Theme.onBackground)

                            Spacer()

                            Toggle("", isOn: $notificationsEnabled)
                                .labelsHidden()
                                .tint(Theme.primary)
                        }
                    }

                    // About
                    SettingsCard {
                        VStack(spacing: 12) {
                            HStack {
                                SettingsIcon(systemName: "info.circle.fill", color: Theme.textMuted)

                                Text("About")
                                    .font(.system(size: 15, weight: .semibold))
                                    .foregroundColor(Theme.onBackground)

                                Spacer()
                            }

                            HStack {
                                Text("Version")
                                    .font(.system(size: 13))
                                    .foregroundColor(Theme.textSecondary)
                                Spacer()
                                Text("1.0.0")
                                    .font(.system(size: 13, weight: .medium))
                                    .foregroundColor(Theme.onBackground)
                            }

                            HStack {
                                Text("Build")
                                    .font(.system(size: 13))
                                    .foregroundColor(Theme.textSecondary)
                                Spacer()
                                Text("KMP")
                                    .font(.system(size: 13, weight: .medium))
                                    .foregroundColor(Theme.onBackground)
                            }
                        }
                    }
                }
                .padding(.horizontal, 20)
                .padding(.bottom, 40)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .onAppear { profileVM.loadProfile() }
    }
}

// MARK: - SettingsIcon

struct SettingsIcon: View {
    let systemName: String
    let color: Color

    var body: some View {
        Image(systemName: systemName)
            .font(.system(size: 18))
            .foregroundColor(color)
            .frame(width: 36, height: 36)
            .background(color.opacity(0.15))
            .clipShape(Circle())
    }
}
