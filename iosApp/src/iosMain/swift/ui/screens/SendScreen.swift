import SwiftUI
import CryptXShared

struct SendScreen: View {
    @EnvironmentObject var txVM: TransactionFlowViewModel
    let onBack: () -> Void
    let onSuccess: () -> Void

    var body: some View {
        VStack(spacing: 0) {
            ScreenHeader(
                title: sendTitle,
                onBackClick: {
                    if txVM.state.step == .input {
                        onBack()
                    } else {
                        txVM.goBack()
                    }
                }
            )

            switch txVM.state.step {
            case .input:
                inputView
            case .confirm:
                confirmView
            case .sending:
                sendingView
            case .success:
                successView
            case .error:
                errorView
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .onDisappear { txVM.reset() }
    }

    // MARK: - Input Step

    private var inputView: some View {
        ScrollView {
            VStack(spacing: 20) {
                // Chain selector
                Text("Network")
                    .font(.system(size: 14, weight: .medium))
                    .foregroundColor(Theme.textSecondary)
                    .frame(maxWidth: .infinity, alignment: .leading)

                ChainPicker(
                    selected: txVM.state.selectedChain,
                    onSelect: { txVM.selectChain($0) }
                )

                // Address
                Text("Recipient Address")
                    .font(.system(size: 14, weight: .medium))
                    .foregroundColor(Theme.textSecondary)
                    .frame(maxWidth: .infinity, alignment: .leading)

                CryptXTextField(
                    placeholder: "Enter or paste address",
                    text: Binding(
                        get: { txVM.state.toAddress },
                        set: { txVM.updateAddress($0) }
                    )
                )

                if !txVM.state.toAddress.isEmpty {
                    HStack(spacing: 4) {
                        Image(systemName: txVM.state.isAddressValid
                              ? "checkmark.circle.fill" : "xmark.circle.fill")
                            .foregroundColor(txVM.state.isAddressValid ? Theme.success : Theme.error)
                            .font(.system(size: 14))
                        Text(txVM.state.isAddressValid ? "Valid address" : "Invalid address")
                            .font(.system(size: 12))
                            .foregroundColor(txVM.state.isAddressValid ? Theme.success : Theme.error)
                    }
                    .frame(maxWidth: .infinity, alignment: .leading)
                }

                // Amount
                Text("Amount")
                    .font(.system(size: 14, weight: .medium))
                    .foregroundColor(Theme.textSecondary)
                    .frame(maxWidth: .infinity, alignment: .leading)

                CryptXTextField(
                    placeholder: "0.0 \(txVM.state.selectedChain.symbol)",
                    text: Binding(
                        get: { txVM.state.amount },
                        set: { txVM.updateAmount($0) }
                    )
                )

                // Fee preview
                if let fee = txVM.state.feeEstimate {
                    FeePreviewCard(fee: fee)
                }

                if txVM.state.isFeeLoading {
                    HStack(spacing: 8) {
                        ProgressView().progressViewStyle(CircularProgressViewStyle(tint: Theme.primary))
                        Text("Estimating fee...")
                            .font(.system(size: 13))
                            .foregroundColor(Theme.textSecondary)
                    }
                }

                if let error = txVM.state.error {
                    ErrorLabel(text: error)
                }

                PrimaryButton(
                    text: "Review Transaction",
                    onClick: {
                        txVM.estimateFee()
                        txVM.proceedToConfirm()
                    },
                    enabled: txVM.state.isAddressValid && !txVM.state.amount.isEmpty
                )
            }
            .padding(.horizontal, 20)
            .padding(.bottom, 40)
        }
    }

    // MARK: - Confirm Step

    private var confirmView: some View {
        ScrollView {
            VStack(spacing: 20) {
                Text("Confirm Transaction")
                    .font(.system(size: 24, weight: .bold))
                    .foregroundColor(Theme.onBackground)
                    .frame(maxWidth: .infinity, alignment: .leading)

                VStack(spacing: 16) {
                    ConfirmRow(label: "Network", value: txVM.state.selectedChain.chainName)
                    ConfirmRow(label: "To", value: txVM.state.toAddress.abbreviated)
                    ConfirmRow(label: "Amount", value: "\(txVM.state.amount) \(txVM.state.selectedChain.symbol)")
                    if let fee = txVM.state.feeEstimate {
                        ConfirmRow(label: "Fee", value: "\(fee.estimatedFee) \(fee.feeUnit)")
                    }
                }
                .padding(16)
                .background(Theme.surfaceCard)
                .cornerRadius(12)

                // PIN entry
                Text("Enter PIN to authorize")
                    .font(.system(size: 14, weight: .medium))
                    .foregroundColor(Theme.textSecondary)
                    .frame(maxWidth: .infinity, alignment: .leading)

                CryptXSecureField(
                    placeholder: "PIN",
                    text: Binding(
                        get: { txVM.state.pin },
                        set: { txVM.updatePin($0) }
                    )
                )

                if let error = txVM.state.error {
                    ErrorLabel(text: error)
                }

                PrimaryButton(
                    text: "Send",
                    onClick: { txVM.send() },
                    enabled: txVM.state.pin.count >= 4
                )

                SecondaryButton(text: "Cancel", onClick: { txVM.goBack() })
            }
            .padding(.horizontal, 20)
            .padding(.bottom, 40)
        }
    }

    // MARK: - Sending

    private var sendingView: some View {
        VStack(spacing: 24) {
            Spacer()
            ProgressView()
                .progressViewStyle(CircularProgressViewStyle(tint: Theme.primary))
                .scaleEffect(2)

            Text("Sending Transaction...")
                .font(.system(size: 18, weight: .semibold))
                .foregroundColor(Theme.onBackground)

            Text("Please wait while your transaction is being processed.")
                .font(.system(size: 14))
                .foregroundColor(Theme.textSecondary)
                .multilineTextAlignment(.center)
            Spacer()
        }
        .padding(.horizontal, 20)
    }

    // MARK: - Success

    private var successView: some View {
        VStack(spacing: 24) {
            Spacer()
            Image(systemName: "checkmark.circle.fill")
                .font(.system(size: 80))
                .foregroundColor(Theme.primary)

            Text("Transaction Sent!")
                .font(.system(size: 28, weight: .bold))
                .foregroundColor(Theme.onBackground)

            if let hash = txVM.state.txHash {
                VStack(spacing: 4) {
                    Text("Transaction Hash")
                        .font(.system(size: 12))
                        .foregroundColor(Theme.textSecondary)
                    Text(hash.abbreviated)
                        .font(.system(size: 14, weight: .medium))
                        .foregroundColor(Theme.primary)
                }
                .padding(12)
                .background(Theme.surfaceCard)
                .cornerRadius(8)
            }

            PrimaryButton(text: "Done", onClick: onSuccess)
            Spacer()
        }
        .padding(.horizontal, 20)
    }

    // MARK: - Error

    private var errorView: some View {
        VStack(spacing: 24) {
            Spacer()
            Image(systemName: "xmark.circle.fill")
                .font(.system(size: 80))
                .foregroundColor(Theme.error)

            Text("Transaction Failed")
                .font(.system(size: 28, weight: .bold))
                .foregroundColor(Theme.onBackground)

            Text(txVM.state.error ?? "An unknown error occurred.")
                .font(.system(size: 14))
                .foregroundColor(Theme.textSecondary)
                .multilineTextAlignment(.center)

            PrimaryButton(text: "Try Again", onClick: { txVM.goBack() })
            Spacer()
        }
        .padding(.horizontal, 20)
    }

    // MARK: - Helpers

    private var sendTitle: String {
        switch txVM.state.step {
        case .input: return "Send"
        case .confirm: return "Confirm"
        case .sending: return "Sending"
        case .success: return "Success"
        case .error: return "Error"
        }
    }
}

// MARK: - FeePreviewCard

struct FeePreviewCard: View {
    let fee: FeeEstimate

    var body: some View {
        HStack {
            VStack(alignment: .leading, spacing: 4) {
                Text("Estimated Fee")
                    .font(.system(size: 12))
                    .foregroundColor(Theme.textSecondary)
                Text("\(fee.estimatedFee) \(fee.feeUnit)")
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundColor(Theme.onBackground)
            }
            Spacer()
            if let fiat = fee.fiatEquivalent {
                Text("≈ $\(fiat)")
                    .font(.system(size: 13))
                    .foregroundColor(Theme.textSecondary)
            }
        }
        .padding(14)
        .background(Theme.surfaceCard)
        .cornerRadius(10)
    }
}

// MARK: - ConfirmRow

struct ConfirmRow: View {
    let label: String
    let value: String

    var body: some View {
        HStack {
            Text(label)
                .font(.system(size: 13))
                .foregroundColor(Theme.textSecondary)
            Spacer()
            Text(value)
                .font(.system(size: 14, weight: .medium))
                .foregroundColor(Theme.onBackground)
                .lineLimit(1)
        }
    }
}

// MARK: - ChainPicker

struct ChainPicker: View {
    let selected: Chain
    let onSelect: (Chain) -> Void

    private let chains: [Chain] = [.ethereum, .bitcoin, .polygon, .bnbChain, .solana]

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 10) {
                ForEach(chains, id: \.self) { chain in
                    Button(action: { onSelect(chain) }) {
                        Text(chain.chainName)
                            .font(.system(size: 13, weight: .medium))
                            .foregroundColor(chain == selected ? Theme.onPrimary : Theme.onBackground)
                            .padding(.horizontal, 16)
                            .padding(.vertical, 10)
                            .background(chain == selected ? Theme.primary : Theme.surfaceCard)
                            .cornerRadius(20)
                    }
                }
            }
        }
    }
}

// MARK: - String helpers

extension String {
    var abbreviated: String {
        guard self.count > 14 else { return self }
        let prefix = self.prefix(8)
        let suffix = self.suffix(6)
        return "\(prefix)...\(suffix)"
    }
}
