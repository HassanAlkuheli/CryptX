import Foundation
import CryptXShared

/// Central dependency container for the iOS app.
/// Wired to REAL blockchain infrastructure — no fake data.
final class DependencyContainer {
    static let shared = DependencyContainer()
    private init() {}

    // MARK: - Platform Abstractions

    private lazy var _secureStorage: SecureStorage = {
        SecureStorageIos()
    }()

    // MARK: - Core Repositories

    private lazy var _walletCoreRepository: WalletCoreRepository = {
        WalletManager(secureStorage: _secureStorage)
    }()

    private lazy var _priceRepository: PriceRepository = {
        BlockchainRepositoryFactory.companion.getPriceRepository()
    }()

    private lazy var _portfolioRepository: PortfolioRepository = {
        PortfolioRepository(
            walletCoreRepository: _walletCoreRepository,
            priceRepository: _priceRepository
        )
    }()

    private lazy var _transactionHistoryRepository: TransactionHistoryRepository = {
        TransactionHistoryRepository(walletCoreRepository: _walletCoreRepository)
    }()

    // MARK: - Use Cases

    private lazy var _validateAddressUseCase: ValidateAddressUseCase = {
        ValidateAddressUseCase()
    }()

    private lazy var _transactionUseCase: TransactionUseCase = {
        TransactionUseCase(walletCoreRepository: _walletCoreRepository)
    }()

    private lazy var _generateReceiveAddressUseCase: GenerateReceiveAddressUseCase = {
        GenerateReceiveAddressUseCase(walletCoreRepository: _walletCoreRepository)
    }()

    private lazy var _estimateFeeUseCase: EstimateFeeUseCase = {
        EstimateFeeUseCase()
    }()

    // MARK: - Shared ViewModels (KMP)

    func makeWalletViewModel() -> WalletViewModel {
        WalletViewModel(portfolioRepository: _portfolioRepository)
    }

    func makeProfileViewModel() -> ProfileViewModel {
        ProfileViewModel(walletCoreRepository: _walletCoreRepository)
    }

    // MARK: - iOS ViewModels

    func makeWalletSetupViewModel() -> WalletSetupViewModel {
        WalletSetupViewModel(walletCoreRepository: _walletCoreRepository)
    }

    func makeTransactionFlowViewModel() -> TransactionFlowViewModel {
        TransactionFlowViewModel(
            transactionUseCase: _transactionUseCase,
            estimateFeeUseCase: _estimateFeeUseCase,
            validateAddressUseCase: _validateAddressUseCase
        )
    }

    func makeReceiveViewModel() -> ReceiveViewModel {
        ReceiveViewModel(generateReceiveAddressUseCase: _generateReceiveAddressUseCase)
    }

    // MARK: - Wrapped ViewModels (for SwiftUI)

    func makeWalletViewModelWrapper() -> WalletViewModelWrapper {
        WalletViewModelWrapper(viewModel: makeWalletViewModel())
    }

    func makeProfileViewModelWrapper() -> ProfileViewModelWrapper {
        ProfileViewModelWrapper(viewModel: makeProfileViewModel())
    }
}
