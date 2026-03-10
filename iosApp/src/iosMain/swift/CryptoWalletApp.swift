import SwiftUI
import CryptXShared

@main
struct CryptoWalletApp: App {
    private let container = DependencyContainer.shared

    var body: some Scene {
        WindowGroup {
            ContentView()
                .environmentObject(container.makeWalletViewModelWrapper())
                .environmentObject(container.makeProfileViewModelWrapper())
                .environmentObject(container.makeSendTransactionViewModelWrapper())
                .environmentObject(container.makeWalletSetupViewModel())
                .environmentObject(container.makeTransactionFlowViewModel())
                .environmentObject(container.makeReceiveViewModel())
        }
    }
}
