import Foundation
import CryptXShared

/// Central dependency container for the iOS app.
/// Lazy factories for all repositories, use cases, and view models.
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

    private lazy var _walletRepository: WalletRepository = {
        WalletRepositoryImpl()
    }()

    private lazy var _networkRepository: NetworkRepository = {
        NetworkRepositoryImpl()
    }()

    private lazy var _profileRepository: ProfileRepository = {
        ProfileRepositoryImpl()
    }()

    private lazy var _symbolPriceRepository: SymbolPriceRepository = {
        SymbolPriceRepositoryImpl()
    }()

    private lazy var _transactionRepository: TransactionRepository = {
        TransactionRepositoryImpl()
    }()

    // MARK: - Use Cases

    private lazy var _validateAddressUseCase: ValidateAddressUseCase = {
        ValidateAddressUseCase()
    }()

    private lazy var _getWalletUseCase: GetWalletUseCase = {
        GetWalletUseCase(walletRepository: _walletRepository)
    }()

    private lazy var _sendTransactionUseCase: SendTransactionUseCase = {
        SendTransactionUseCase(
            walletRepository: _walletRepository,
            networkRepository: _networkRepository,
            validateAddressUseCase: _validateAddressUseCase
        )
    }()

    private lazy var _getProfileUseCase: GetProfileUseCase = {
        GetProfileUseCase(profileRepository: _profileRepository)
    }()

    private lazy var _getHoldingUseCase: GetHoldingUseCase = {
        GetHoldingUseCase(
            walletRepository: _walletRepository,
            priceRepository: _symbolPriceRepository
        )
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
        WalletViewModel(getWalletUseCase: _getWalletUseCase)
    }

    func makeSendTransactionViewModel() -> SendTransactionViewModel {
        SendTransactionViewModel(
            sendTransactionUseCase: _sendTransactionUseCase,
            validateAddressUseCase: _validateAddressUseCase
        )
    }

    func makeProfileViewModel() -> ProfileViewModel {
        ProfileViewModel(getProfileUseCase: _getProfileUseCase)
    }

    func makeHoldingViewModel() -> HoldingViewModel {
        HoldingViewModel(getHoldingUseCase: _getHoldingUseCase)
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

    func makeSendTransactionViewModelWrapper() -> SendTransactionViewModelWrapper {
        SendTransactionViewModelWrapper(viewModel: makeSendTransactionViewModel())
    }

    func makeHoldingViewModelWrapper() -> HoldingViewModelWrapper {
        HoldingViewModelWrapper(viewModel: makeHoldingViewModel())
    }
}
