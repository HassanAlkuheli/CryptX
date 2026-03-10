import SwiftUI
import CryptXShared

// MARK: - SendStep / SendFlowState

enum SendStep {
    case input, confirm, sending, success, error
}

struct SendFlowState {
    var selectedChain: Chain = .ethereum
    var toAddress: String = ""
    var amount: String = ""
    var pin: String = ""
    var isAddressValid: Bool = false
    var feeEstimate: FeeEstimate? = nil
    var isFeeLoading: Bool = false
    var isSending: Bool = false
    var txHash: String? = nil
    var error: String? = nil
    var step: SendStep = .input
}

// MARK: - TransactionFlowViewModel

/// iOS ViewModel for the multi-chain send flow.
class TransactionFlowViewModel: ObservableObject {
    private let transactionUseCase: TransactionUseCase
    private let estimateFeeUseCase: EstimateFeeUseCase
    private let validateAddressUseCase: ValidateAddressUseCase

    @Published var state = SendFlowState()

    init(
        transactionUseCase: TransactionUseCase,
        estimateFeeUseCase: EstimateFeeUseCase,
        validateAddressUseCase: ValidateAddressUseCase
    ) {
        self.transactionUseCase = transactionUseCase
        self.estimateFeeUseCase = estimateFeeUseCase
        self.validateAddressUseCase = validateAddressUseCase
    }

    func selectChain(_ chain: Chain) {
        state = SendFlowState(
            selectedChain: chain,
            feeEstimate: estimateFeeUseCase.getDefaultFee(chain: chain)
        )
    }

    func updateAddress(_ address: String) {
        let valid = validateAddressUseCase.execute(address: address, chain: state.selectedChain)
        state.toAddress = address
        state.isAddressValid = valid
        state.error = nil
    }

    func updateAmount(_ amount: String) {
        state.amount = amount
        state.error = nil
    }

    func updatePin(_ pin: String) {
        state.pin = pin
        state.error = nil
    }

    func estimateFee() {
        guard !state.toAddress.isEmpty, !state.amount.isEmpty else { return }
        state.isFeeLoading = true

        estimateFeeUseCase.execute(
            chain: state.selectedChain,
            fromAddress: "",
            toAddress: state.toAddress,
            amount: state.amount
        ) { [weak self] result, error in
            DispatchQueue.main.async {
                guard let self = self else { return }
                self.state.isFeeLoading = false
                if let fee = result {
                    self.state.feeEstimate = fee
                } else {
                    self.state.feeEstimate = self.estimateFeeUseCase.getDefaultFee(chain: self.state.selectedChain)
                }
            }
        }
    }

    func proceedToConfirm() {
        state.step = .confirm
        state.error = nil
    }

    func goBack() {
        switch state.step {
        case .confirm: state.step = .input
        case .error: state.step = .input; state.error = nil
        case .success: state = SendFlowState()
        default: break
        }
    }

    func send() {
        guard !state.pin.isEmpty else {
            state.error = "PIN is required"
            return
        }
        state.step = .sending
        state.isSending = true
        state.error = nil

        transactionUseCase.sendNativeToken(
            chain: state.selectedChain,
            toAddress: state.toAddress,
            amount: state.amount,
            pin: state.pin
        ) { [weak self] result, error in
            DispatchQueue.main.async {
                guard let self = self else { return }
                self.state.isSending = false
                if let txHash = result {
                    self.state.step = .success
                    self.state.txHash = txHash
                } else {
                    self.state.step = .error
                    self.state.error = error?.localizedDescription ?? "Transaction failed"
                }
            }
        }
    }

    func reset() {
        state = SendFlowState()
    }
}
