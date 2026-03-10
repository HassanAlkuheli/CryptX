import SwiftUI
import CryptXShared

// MARK: - WalletViewModelWrapper

/// Wraps the KMP shared WalletViewModel and publishes PortfolioState changes to SwiftUI.
class WalletViewModelWrapper: ObservableObject {
    let viewModel: WalletViewModel
    @Published var state: PortfolioState
    private var flowWrapper: FlowWrapper<PortfolioState>?

    init(viewModel: WalletViewModel) {
        self.viewModel = viewModel
        self.state = viewModel.state.value as! PortfolioState

        let wrapper = FlowWrapper<PortfolioState>(flow: viewModel.state)
        self.flowWrapper = wrapper
        wrapper.subscribe { [weak self] newState in
            DispatchQueue.main.async {
                self?.state = newState as! PortfolioState
            }
        }
    }

    func loadWallet() { viewModel.loadWallet() }
    func refresh() { viewModel.refresh() }

    deinit { flowWrapper?.unsubscribe() }
}

// MARK: - ProfileViewModelWrapper

/// Wraps the KMP shared ProfileViewModel.
class ProfileViewModelWrapper: ObservableObject {
    let viewModel: ProfileViewModel
    @Published var state: RealProfileState
    private var flowWrapper: FlowWrapper<RealProfileState>?

    init(viewModel: ProfileViewModel) {
        self.viewModel = viewModel
        self.state = viewModel.state.value as! RealProfileState

        let wrapper = FlowWrapper<RealProfileState>(flow: viewModel.state)
        self.flowWrapper = wrapper
        wrapper.subscribe { [weak self] newState in
            DispatchQueue.main.async {
                self?.state = newState as! RealProfileState
            }
        }
    }

    func loadProfile() { viewModel.loadProfile() }

    func signOut(onComplete: @escaping () -> Void) {
        viewModel.signOut(onComplete: onComplete)
    }

    deinit { flowWrapper?.unsubscribe() }
}
