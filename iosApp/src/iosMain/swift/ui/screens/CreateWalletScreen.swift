import SwiftUI
import CryptXShared

struct CreateWalletScreen: View {
    @EnvironmentObject var setupVM: WalletSetupViewModel
    let onWalletCreated: () -> Void
    let onBack: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            ScreenHeader(
                title: stepTitle,
                onBackClick: {
                    if setupVM.createState.step == .name {
                        onBack()
                    } else {
                        setupVM.goBackCreateStep()
                    }
                }
            )

            ScrollView {
                VStack(spacing: 24) {
                    // Step indicator
                    StepIndicator(current: stepIndex, total: 4)
                        .padding(.horizontal, 20)

                    switch setupVM.createState.step {
                    case .name:
                        nameStep
                    case .pin:
                        pinStep
                    case .mnemonic:
                        mnemonicStep
                    case .confirm:
                        confirmStep
                    case .done:
                        doneStep
                    }
                }
                .padding(.bottom, 40)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .onDisappear { setupVM.resetCreate() }
    }

    // MARK: - Steps

    private var nameStep: some View {
        VStack(spacing: 20) {
            Text("Name your wallet")
                .font(.system(size: 24, weight: .bold))
                .foregroundColor(Theme.onBackground)
                .frame(maxWidth: .infinity, alignment: .leading)

            Text("Give your wallet a memorable name.")
                .font(.system(size: 14))
                .foregroundColor(Theme.textSecondary)
                .frame(maxWidth: .infinity, alignment: .leading)

            CryptXTextField(
                placeholder: "Wallet Name",
                text: Binding(
                    get: { setupVM.createState.walletName },
                    set: { setupVM.setCreateWalletName($0) }
                )
            )

            if let error = setupVM.createState.error {
                ErrorLabel(text: error)
            }

            PrimaryButton(text: "Continue", onClick: { setupVM.proceedCreateStep() },
                          enabled: !setupVM.createState.walletName.isEmpty)
        }
        .padding(.horizontal, 20)
    }

    private var pinStep: some View {
        VStack(spacing: 20) {
            Text("Set a PIN")
                .font(.system(size: 24, weight: .bold))
                .foregroundColor(Theme.onBackground)
                .frame(maxWidth: .infinity, alignment: .leading)

            Text("This PIN secures your wallet. Use at least 4 digits.")
                .font(.system(size: 14))
                .foregroundColor(Theme.textSecondary)
                .frame(maxWidth: .infinity, alignment: .leading)

            CryptXSecureField(
                placeholder: "PIN",
                text: Binding(
                    get: { setupVM.createState.pin },
                    set: { setupVM.setCreatePin($0) }
                )
            )

            CryptXSecureField(
                placeholder: "Confirm PIN",
                text: Binding(
                    get: { setupVM.createState.confirmPin },
                    set: { setupVM.setCreateConfirmPin($0) }
                )
            )

            if let error = setupVM.createState.error {
                ErrorLabel(text: error)
            }

            if setupVM.createState.isCreating {
                ProgressView()
                    .progressViewStyle(CircularProgressViewStyle(tint: Theme.primary))
                    .padding()
            } else {
                PrimaryButton(
                    text: "Create Wallet",
                    onClick: { setupVM.proceedCreateStep() },
                    enabled: setupVM.createState.pin.count >= 4
                        && setupVM.createState.confirmPin.count >= 4
                )
            }
        }
        .padding(.horizontal, 20)
    }

    private var mnemonicStep: some View {
        VStack(spacing: 20) {
            Text("Recovery Phrase")
                .font(.system(size: 24, weight: .bold))
                .foregroundColor(Theme.onBackground)
                .frame(maxWidth: .infinity, alignment: .leading)

            Text("Write down these words in order and store them safely. This is the only way to recover your wallet.")
                .font(.system(size: 14))
                .foregroundColor(Theme.textSecondary)
                .frame(maxWidth: .infinity, alignment: .leading)

            MnemonicGrid(words: setupVM.createState.mnemonic)
                .padding(.vertical, 8)

            HStack(spacing: 12) {
                Image(systemName: "exclamationmark.triangle.fill")
                    .foregroundColor(Theme.secondary)
                Text("Never share your recovery phrase with anyone")
                    .font(.system(size: 12))
                    .foregroundColor(Theme.textSecondary)
            }
            .padding(12)
            .background(Theme.surfaceCard)
            .cornerRadius(8)

            PrimaryButton(text: "I've saved it", onClick: { setupVM.proceedCreateStep() })
        }
        .padding(.horizontal, 20)
    }

    private var confirmStep: some View {
        VStack(spacing: 20) {
            Text("Verify Phrase")
                .font(.system(size: 24, weight: .bold))
                .foregroundColor(Theme.onBackground)
                .frame(maxWidth: .infinity, alignment: .leading)

            Text("Confirm you've saved your recovery phrase by acknowledging below.")
                .font(.system(size: 14))
                .foregroundColor(Theme.textSecondary)
                .frame(maxWidth: .infinity, alignment: .leading)

            // Show first/last word as a quick check
            if setupVM.createState.mnemonic.count >= 2 {
                VStack(spacing: 12) {
                    HStack {
                        Text("Word #1:")
                            .foregroundColor(Theme.textSecondary)
                        Spacer()
                        Text(setupVM.createState.mnemonic.first ?? "")
                            .font(.system(size: 16, weight: .bold))
                            .foregroundColor(Theme.primary)
                    }
                    HStack {
                        Text("Word #\(setupVM.createState.mnemonic.count):")
                            .foregroundColor(Theme.textSecondary)
                        Spacer()
                        Text(setupVM.createState.mnemonic.last ?? "")
                            .font(.system(size: 16, weight: .bold))
                            .foregroundColor(Theme.primary)
                    }
                }
                .padding(16)
                .background(Theme.surfaceCard)
                .cornerRadius(12)
            }

            PrimaryButton(text: "Confirm & Finish", onClick: { setupVM.proceedCreateStep() })
        }
        .padding(.horizontal, 20)
    }

    private var doneStep: some View {
        VStack(spacing: 24) {
            Spacer().frame(height: 40)

            Image(systemName: "checkmark.circle.fill")
                .font(.system(size: 80))
                .foregroundColor(Theme.primary)

            Text("Wallet Created!")
                .font(.system(size: 28, weight: .bold))
                .foregroundColor(Theme.onBackground)

            Text("Your wallet '\(setupVM.createState.walletName)' is ready to use.")
                .font(.system(size: 16))
                .foregroundColor(Theme.textSecondary)
                .multilineTextAlignment(.center)

            PrimaryButton(text: "Go to Dashboard", onClick: onWalletCreated)
        }
        .padding(.horizontal, 20)
    }

    // MARK: - Helpers

    private var stepTitle: String {
        switch setupVM.createState.step {
        case .name: return "Create Wallet"
        case .pin: return "Set PIN"
        case .mnemonic: return "Recovery Phrase"
        case .confirm: return "Verify"
        case .done: return "Success"
        }
    }

    private var stepIndex: Int {
        switch setupVM.createState.step {
        case .name: return 0
        case .pin: return 1
        case .mnemonic: return 2
        case .confirm: return 3
        case .done: return 4
        }
    }
}

// MARK: - Supporting Views

struct StepIndicator: View {
    let current: Int
    let total: Int

    var body: some View {
        HStack(spacing: 8) {
            ForEach(0..<total, id: \.self) { index in
                Capsule()
                    .fill(index <= current ? Theme.primary : Theme.surfaceCard)
                    .frame(height: 4)
            }
        }
    }
}

struct MnemonicGrid: View {
    let words: [String]

    var body: some View {
        LazyVGrid(columns: [
            GridItem(.flexible()),
            GridItem(.flexible()),
            GridItem(.flexible())
        ], spacing: 10) {
            ForEach(Array(words.enumerated()), id: \.offset) { index, word in
                HStack(spacing: 4) {
                    Text("\(index + 1)")
                        .font(.system(size: 11, weight: .bold))
                        .foregroundColor(Theme.textMuted)
                        .frame(width: 20, alignment: .trailing)
                    Text(word)
                        .font(.system(size: 14, weight: .medium))
                        .foregroundColor(Theme.onBackground)
                }
                .padding(.horizontal, 8)
                .padding(.vertical, 10)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(Theme.surfaceCard)
                .cornerRadius(8)
            }
        }
    }
}

struct CryptXTextField: View {
    var placeholder: String
    @Binding var text: String

    var body: some View {
        TextField("", text: $text)
            .placeholder(when: text.isEmpty) {
                Text(placeholder).foregroundColor(Theme.textMuted)
            }
            .font(.system(size: 16))
            .foregroundColor(Theme.onBackground)
            .padding(16)
            .background(Theme.surfaceCard)
            .cornerRadius(12)
            .overlay(
                RoundedRectangle(cornerRadius: 12)
                    .stroke(Theme.zinc700, lineWidth: 1)
            )
    }
}

struct CryptXSecureField: View {
    var placeholder: String
    @Binding var text: String

    var body: some View {
        SecureField("", text: $text)
            .placeholder(when: text.isEmpty) {
                Text(placeholder).foregroundColor(Theme.textMuted)
            }
            .font(.system(size: 16))
            .foregroundColor(Theme.onBackground)
            .padding(16)
            .background(Theme.surfaceCard)
            .cornerRadius(12)
            .overlay(
                RoundedRectangle(cornerRadius: 12)
                    .stroke(Theme.zinc700, lineWidth: 1)
            )
            .keyboardType(.numberPad)
    }
}

struct ErrorLabel: View {
    let text: String

    var body: some View {
        HStack(spacing: 6) {
            Image(systemName: "exclamationmark.circle.fill")
                .foregroundColor(Theme.error)
                .font(.system(size: 14))
            Text(text)
                .font(.system(size: 13))
                .foregroundColor(Theme.error)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

// MARK: - Placeholder view modifier

extension View {
    func placeholder<Content: View>(
        when shouldShow: Bool,
        alignment: Alignment = .leading,
        @ViewBuilder placeholder: () -> Content
    ) -> some View {
        ZStack(alignment: alignment) {
            placeholder().opacity(shouldShow ? 1 : 0)
            self
        }
    }
}
