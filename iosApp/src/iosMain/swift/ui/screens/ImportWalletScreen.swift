import SwiftUI
import CryptXShared

struct ImportWalletScreen: View {
    @EnvironmentObject var setupVM: WalletSetupViewModel
    let onWalletImported: () -> Void
    let onBack: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            ScreenHeader(
                title: stepTitle,
                onBackClick: {
                    if setupVM.importState.step == .name {
                        onBack()
                    } else {
                        setupVM.goBackImportStep()
                    }
                }
            )

            ScrollView {
                VStack(spacing: 24) {
                    StepIndicator(current: stepIndex, total: 3)
                        .padding(.horizontal, 20)

                    switch setupVM.importState.step {
                    case .name:
                        nameStep
                    case .pin:
                        pinStep
                    case .mnemonic:
                        mnemonicInputStep
                    case .done:
                        doneStep
                    }
                }
                .padding(.bottom, 40)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .onDisappear { setupVM.resetImport() }
    }

    // MARK: - Steps

    private var nameStep: some View {
        VStack(spacing: 20) {
            Text("Name your wallet")
                .font(.system(size: 24, weight: .bold))
                .foregroundColor(Theme.onBackground)
                .frame(maxWidth: .infinity, alignment: .leading)

            Text("Give your imported wallet a recognizable name.")
                .font(.system(size: 14))
                .foregroundColor(Theme.textSecondary)
                .frame(maxWidth: .infinity, alignment: .leading)

            CryptXTextField(
                placeholder: "Wallet Name",
                text: Binding(
                    get: { setupVM.importState.walletName },
                    set: { setupVM.setImportWalletName($0) }
                )
            )

            if let error = setupVM.importState.error {
                ErrorLabel(text: error)
            }

            PrimaryButton(text: "Continue", onClick: { setupVM.proceedImportStep() },
                          enabled: !setupVM.importState.walletName.isEmpty)
        }
        .padding(.horizontal, 20)
    }

    private var pinStep: some View {
        VStack(spacing: 20) {
            Text("Set a PIN")
                .font(.system(size: 24, weight: .bold))
                .foregroundColor(Theme.onBackground)
                .frame(maxWidth: .infinity, alignment: .leading)

            Text("Secure your imported wallet with a PIN.")
                .font(.system(size: 14))
                .foregroundColor(Theme.textSecondary)
                .frame(maxWidth: .infinity, alignment: .leading)

            CryptXSecureField(
                placeholder: "PIN",
                text: Binding(
                    get: { setupVM.importState.pin },
                    set: { setupVM.setImportPin($0) }
                )
            )

            CryptXSecureField(
                placeholder: "Confirm PIN",
                text: Binding(
                    get: { setupVM.importState.confirmPin },
                    set: { setupVM.setImportConfirmPin($0) }
                )
            )

            if let error = setupVM.importState.error {
                ErrorLabel(text: error)
            }

            PrimaryButton(
                text: "Continue",
                onClick: { setupVM.proceedImportStep() },
                enabled: setupVM.importState.pin.count >= 4
                    && setupVM.importState.confirmPin.count >= 4
            )
        }
        .padding(.horizontal, 20)
    }

    private var mnemonicInputStep: some View {
        VStack(spacing: 20) {
            Text("Enter Recovery Phrase")
                .font(.system(size: 24, weight: .bold))
                .foregroundColor(Theme.onBackground)
                .frame(maxWidth: .infinity, alignment: .leading)

            Text("Enter your 12 or 24 word mnemonic phrase, separated by spaces.")
                .font(.system(size: 14))
                .foregroundColor(Theme.textSecondary)
                .frame(maxWidth: .infinity, alignment: .leading)

            TextEditor(text: Binding(
                get: { setupVM.importState.mnemonicInput },
                set: { setupVM.setMnemonicInput($0) }
            ))
            .font(.system(size: 15))
            .foregroundColor(Theme.onBackground)
            .scrollContentBackground(.hidden)
            .frame(minHeight: 120)
            .padding(12)
            .background(Theme.surfaceCard)
            .cornerRadius(12)
            .overlay(
                RoundedRectangle(cornerRadius: 12)
                    .stroke(Theme.zinc700, lineWidth: 1)
            )

            let wordCount = setupVM.importState.mnemonicInput
                .trimmingCharacters(in: .whitespacesAndNewlines)
                .components(separatedBy: .whitespaces)
                .filter { !$0.isEmpty }
                .count
            Text("\(wordCount) words entered")
                .font(.system(size: 12))
                .foregroundColor(wordCount == 12 || wordCount == 24 ? Theme.success : Theme.textMuted)
                .frame(maxWidth: .infinity, alignment: .leading)

            if let error = setupVM.importState.error {
                ErrorLabel(text: error)
            }

            if setupVM.importState.isImporting {
                ProgressView()
                    .progressViewStyle(CircularProgressViewStyle(tint: Theme.primary))
                    .padding()
            } else {
                PrimaryButton(
                    text: "Import Wallet",
                    onClick: { setupVM.proceedImportStep() },
                    enabled: wordCount == 12 || wordCount == 24
                )
            }
        }
        .padding(.horizontal, 20)
    }

    private var doneStep: some View {
        VStack(spacing: 24) {
            Spacer().frame(height: 40)

            Image(systemName: "checkmark.circle.fill")
                .font(.system(size: 80))
                .foregroundColor(Theme.primary)

            Text("Wallet Imported!")
                .font(.system(size: 28, weight: .bold))
                .foregroundColor(Theme.onBackground)

            Text("Your wallet '\(setupVM.importState.walletName)' has been imported successfully.")
                .font(.system(size: 16))
                .foregroundColor(Theme.textSecondary)
                .multilineTextAlignment(.center)

            PrimaryButton(text: "Go to Dashboard", onClick: onWalletImported)
        }
        .padding(.horizontal, 20)
    }

    // MARK: - Helpers

    private var stepTitle: String {
        switch setupVM.importState.step {
        case .name: return "Import Wallet"
        case .pin: return "Set PIN"
        case .mnemonic: return "Recovery Phrase"
        case .done: return "Success"
        }
    }

    private var stepIndex: Int {
        switch setupVM.importState.step {
        case .name: return 0
        case .pin: return 1
        case .mnemonic: return 2
        case .done: return 3
        }
    }
}
