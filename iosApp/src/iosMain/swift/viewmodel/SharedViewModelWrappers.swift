import SwiftUI
import CryptXShared

// MARK: - WalletViewModelWrapper

/// Wraps the KMP shared WalletViewModel and publishes WalletState changes to SwiftUI.
class WalletViewModelWrapper: ObservableObject {
    let viewModel: WalletViewModel
    @Published var state: WalletState
    private var flowWrapper: FlowWrapper<WalletState>?

    init(viewModel: WalletViewModel) {
        self.viewModel = viewModel
        self.state = viewModel.state.value as! WalletState

        let wrapper = FlowWrapper<WalletState>(flow: viewModel.state)
        self.flowWrapper = wrapper
        wrapper.subscribe { [weak self] newState in
            DispatchQueue.main.async {
                self?.state = newState as! WalletState
            }
        }
    }

    func loadWallet() { viewModel.loadWallet() }
    func refresh() { viewModel.refresh() }

    deinit { flowWrapper?.unsubscribe() }
}

// MARK: - SendTransactionViewModelWrapper

/// Wraps the KMP shared SendTransactionViewModel.
class SendTransactionViewModelWrapper: ObservableObject {
    let viewModel: SendTransactionViewModel
    @Published var state: SendTransactionState
    private var flowWrapper: FlowWrapper<SendTransactionState>?

    init(viewModel: SendTransactionViewModel) {
        self.viewModel = viewModel
        self.state = viewModel.state.value as! SendTransactionState

        let wrapper = FlowWrapper<SendTransactionState>(flow: viewModel.state)
        self.flowWrapper = wrapper
        wrapper.subscribe { [weak self] newState in
            DispatchQueue.main.async {
                self?.state = newState as! SendTransactionState
            }
        }
    }

    func validateAddress(_ address: String) -> Bool {
        return viewModel.validateAddress(address: address)
    }

    func send(to: String, amount: String, symbol: String) {
        viewModel.send(to: to, amount: amount, symbol: symbol)
    }

    func reset() { viewModel.reset() }

    deinit { flowWrapper?.unsubscribe() }
}

// MARK: - ProfileViewModelWrapper

/// Wraps the KMP shared ProfileViewModel.
class ProfileViewModelWrapper: ObservableObject {
    let viewModel: ProfileViewModel
    @Published var state: ProfileState
    private var flowWrapper: FlowWrapper<ProfileState>?

    init(viewModel: ProfileViewModel) {
        self.viewModel = viewModel
        self.state = viewModel.state.value as! ProfileState

        let wrapper = FlowWrapper<ProfileState>(flow: viewModel.state)
        self.flowWrapper = wrapper
        wrapper.subscribe { [weak self] newState in
            DispatchQueue.main.async {
                self?.state = newState as! ProfileState
            }
        }
    }

    func loadProfile() { viewModel.loadProfile() }

    deinit { flowWrapper?.unsubscribe() }
}

// MARK: - HoldingViewModelWrapper

/// Wraps the KMP shared HoldingViewModel.
class HoldingViewModelWrapper: ObservableObject {
    let viewModel: HoldingViewModel
    @Published var state: HoldingState
    private var flowWrapper: FlowWrapper<HoldingState>?

    init(viewModel: HoldingViewModel) {
        self.viewModel = viewModel
        self.state = viewModel.state.value as! HoldingState

        let wrapper = FlowWrapper<HoldingState>(flow: viewModel.state)
        self.flowWrapper = wrapper
        wrapper.subscribe { [weak self] newState in
            DispatchQueue.main.async {
                self?.state = newState as! HoldingState
            }
        }
    }

    func loadHolding(symbol: String) { viewModel.loadHolding(symbol: symbol) }

    deinit { flowWrapper?.unsubscribe() }
}
