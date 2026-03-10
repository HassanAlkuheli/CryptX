import SwiftUI
import LocalAuthentication

struct SecurityScreen: View {
    let onBack: () -> Void

    @State private var isBiometricEnabled = false
    @State private var showPinChange = false
    @State private var currentPin = ""
    @State private var newPin = ""
    @State private var confirmNewPin = ""
    @State private var pinError: String?
    @State private var pinSuccess = false
    @State private var biometricType: String = "Face ID"

    var body: some View {
        VStack(spacing: 0) {
            ScreenHeader(title: "Security", onBackClick: onBack)

            ScrollView {
                VStack(spacing: 16) {
                    // Biometric Authentication
                    SettingsCard {
                        VStack(spacing: 16) {
                            HStack {
                                Image(systemName: biometricIcon)
                                    .font(.system(size: 22))
                                    .foregroundColor(Theme.primary)
                                    .frame(width: 40, height: 40)
                                    .background(Theme.primary.opacity(0.15))
                                    .clipShape(Circle())

                                VStack(alignment: .leading, spacing: 2) {
                                    Text(biometricType)
                                        .font(.system(size: 15, weight: .semibold))
                                        .foregroundColor(Theme.onBackground)
                                    Text("Use biometrics to authorize transactions")
                                        .font(.system(size: 12))
                                        .foregroundColor(Theme.textSecondary)
                                }

                                Spacer()

                                Toggle("", isOn: $isBiometricEnabled)
                                    .labelsHidden()
                                    .tint(Theme.primary)
                                    .onChange(of: isBiometricEnabled) { newValue in
                                        if newValue { authenticateBiometric() }
                                    }
                            }
                        }
                    }

                    // Change PIN
                    SettingsCard {
                        VStack(spacing: 16) {
                            HStack {
                                Image(systemName: "lock.rotation")
                                    .font(.system(size: 22))
                                    .foregroundColor(Theme.primary)
                                    .frame(width: 40, height: 40)
                                    .background(Theme.primary.opacity(0.15))
                                    .clipShape(Circle())

                                VStack(alignment: .leading, spacing: 2) {
                                    Text("Change PIN")
                                        .font(.system(size: 15, weight: .semibold))
                                        .foregroundColor(Theme.onBackground)
                                    Text("Update your wallet PIN")
                                        .font(.system(size: 12))
                                        .foregroundColor(Theme.textSecondary)
                                }

                                Spacer()

                                Button(action: { showPinChange.toggle() }) {
                                    Image(systemName: showPinChange ? "chevron.up" : "chevron.down")
                                        .foregroundColor(Theme.textSecondary)
                                }
                            }

                            if showPinChange {
                                VStack(spacing: 12) {
                                    CryptXSecureField(
                                        placeholder: "Current PIN",
                                        text: $currentPin
                                    )
                                    CryptXSecureField(
                                        placeholder: "New PIN",
                                        text: $newPin
                                    )
                                    CryptXSecureField(
                                        placeholder: "Confirm New PIN",
                                        text: $confirmNewPin
                                    )

                                    if let error = pinError {
                                        ErrorLabel(text: error)
                                    }

                                    if pinSuccess {
                                        HStack(spacing: 6) {
                                            Image(systemName: "checkmark.circle.fill")
                                                .foregroundColor(Theme.success)
                                            Text("PIN changed successfully")
                                                .font(.system(size: 13))
                                                .foregroundColor(Theme.success)
                                        }
                                        .frame(maxWidth: .infinity, alignment: .leading)
                                    }

                                    PrimaryButton(
                                        text: "Update PIN",
                                        onClick: { changePin() },
                                        enabled: currentPin.count >= 4
                                            && newPin.count >= 4
                                            && confirmNewPin.count >= 4
                                    )
                                }
                            }
                        }
                    }

                    // Backup Reminder
                    SettingsCard {
                        HStack(spacing: 12) {
                            Image(systemName: "exclamationmark.shield.fill")
                                .font(.system(size: 22))
                                .foregroundColor(Theme.secondary)
                                .frame(width: 40, height: 40)
                                .background(Theme.secondary.opacity(0.15))
                                .clipShape(Circle())

                            VStack(alignment: .leading, spacing: 2) {
                                Text("Backup Your Wallet")
                                    .font(.system(size: 15, weight: .semibold))
                                    .foregroundColor(Theme.onBackground)
                                Text("Make sure you have saved your recovery phrase securely.")
                                    .font(.system(size: 12))
                                    .foregroundColor(Theme.textSecondary)
                            }
                        }
                    }
                }
                .padding(.horizontal, 20)
                .padding(.bottom, 40)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .onAppear { checkBiometricType() }
    }

    // MARK: - Biometric

    private var biometricIcon: String {
        biometricType == "Face ID" ? "faceid" : "touchid"
    }

    private func checkBiometricType() {
        let context = LAContext()
        var error: NSError?
        if context.canEvaluatePolicy(.deviceOwnerAuthenticationWithBiometrics, error: &error) {
            switch context.biometryType {
            case .faceID: biometricType = "Face ID"
            case .touchID: biometricType = "Touch ID"
            default: biometricType = "Biometrics"
            }
        }
    }

    private func authenticateBiometric() {
        let context = LAContext()
        context.evaluatePolicy(
            .deviceOwnerAuthenticationWithBiometrics,
            localizedReason: "Enable biometric authentication for CryptX"
        ) { success, error in
            DispatchQueue.main.async {
                if !success {
                    isBiometricEnabled = false
                }
            }
        }
    }

    // MARK: - PIN

    private func changePin() {
        pinError = nil
        pinSuccess = false

        guard newPin == confirmNewPin else {
            pinError = "New PINs do not match"
            return
        }
        guard newPin != currentPin else {
            pinError = "New PIN must be different"
            return
        }

        // In a real app this would verify currentPin then update
        pinSuccess = true
        currentPin = ""
        newPin = ""
        confirmNewPin = ""
    }
}

// MARK: - SettingsCard

struct SettingsCard<Content: View>: View {
    let content: Content

    init(@ViewBuilder content: () -> Content) {
        self.content = content()
    }

    var body: some View {
        content
            .padding(16)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Theme.surfaceCard.opacity(0.5))
            .cornerRadius(12)
            .overlay(
                RoundedRectangle(cornerRadius: 12)
                    .stroke(Theme.zinc700, lineWidth: 1)
            )
    }
}
