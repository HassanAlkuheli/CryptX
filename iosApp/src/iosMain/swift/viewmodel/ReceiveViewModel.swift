import SwiftUI
import CryptXShared

// MARK: - ReceiveState

struct ReceiveState {
    var selectedChain: Chain = .ethereum
    var addressInfo: ReceiveAddressInfo? = nil
    var allAddresses: [ReceiveAddressInfo] = []
    var isLoading: Bool = false
    var error: String? = nil
}

// MARK: - ReceiveViewModel

/// iOS ViewModel for the receive screen.
class ReceiveViewModel: ObservableObject {
    private let generateReceiveAddressUseCase: GenerateReceiveAddressUseCase

    @Published var state = ReceiveState()

    init(generateReceiveAddressUseCase: GenerateReceiveAddressUseCase) {
        self.generateReceiveAddressUseCase = generateReceiveAddressUseCase
    }

    func loadAddress(chain: Chain) {
        state.selectedChain = chain
        state.isLoading = true
        state.error = nil

        generateReceiveAddressUseCase.execute(chain: chain) { [weak self] result, error in
            DispatchQueue.main.async {
                guard let self = self else { return }
                self.state.isLoading = false
                if let info = result {
                    self.state.addressInfo = info
                } else {
                    self.state.error = error?.localizedDescription ?? "Failed to load address"
                }
            }
        }
    }

    func loadAllAddresses() {
        state.isLoading = true
        state.error = nil

        generateReceiveAddressUseCase.executeAll { [weak self] result, error in
            DispatchQueue.main.async {
                guard let self = self else { return }
                self.state.isLoading = false
                if let addresses = result {
                    self.state.allAddresses = addresses
                    self.state.addressInfo = addresses.first
                } else {
                    self.state.error = error?.localizedDescription ?? "Failed to load addresses"
                }
            }
        }
    }

    func selectChain(_ chain: Chain) {
        if let existing = state.allAddresses.first(where: { $0.chain == chain }) {
            state.selectedChain = chain
            state.addressInfo = existing
        } else {
            loadAddress(chain: chain)
        }
    }
}
