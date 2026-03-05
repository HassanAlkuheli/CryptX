import SwiftUI
import CryptXShared

// MARK: - CreateWalletStep / CreateWalletState

enum CreateWalletStep {
    case name, pin, mnemonic, confirm, done
}

struct CreateWalletState {
    var walletName: String = ""
    var pin: String = ""
    var confirmPin: String = ""
    var mnemonic: [String] = []
    var isCreating: Bool = false
    var isCreated: Bool = false
    var error: String? = nil
    var step: CreateWalletStep = .name
}

// MARK: - ImportWalletStep / ImportWalletState

enum ImportWalletStep {
    case name, pin, mnemonic, done
}

struct ImportWalletState {
    var walletName: String = ""
    var pin: String = ""
    var confirmPin: String = ""
    var mnemonicInput: String = ""
    var isImporting: Bool = false
    var isImported: Bool = false
    var error: String? = nil
    var step: ImportWalletStep = .name
}

// MARK: - WalletSetupViewModel

/// ViewModel for create / import wallet flows on iOS.
/// Uses the KMP WalletCoreRepository under the hood.
class WalletSetupViewModel: ObservableObject {
    private let walletCoreRepository: WalletCoreRepository

    @Published var createState = CreateWalletState()
    @Published var importState = ImportWalletState()

    init(walletCoreRepository: WalletCoreRepository) {
        self.walletCoreRepository = walletCoreRepository
    }

    // MARK: Create wallet

    func setCreateWalletName(_ name: String) {
        createState.walletName = name
        createState.error = nil
    }

    func setCreatePin(_ pin: String) {
        createState.pin = pin
        createState.error = nil
    }

    func setCreateConfirmPin(_ pin: String) {
        createState.confirmPin = pin
        createState.error = nil
    }

    func proceedCreateStep() {
        switch createState.step {
        case .name:
            guard !createState.walletName.trimmingCharacters(in: .whitespaces).isEmpty else {
                createState.error = "Wallet name is required"
                return
            }
            createState.step = .pin
            createState.error = nil

        case .pin:
            guard createState.pin.count >= 4 else {
                createState.error = "PIN must be at least 4 digits"
                return
            }
            guard createState.pin == createState.confirmPin else {
                createState.error = "PINs do not match"
                return
            }
            doCreateWallet()

        case .mnemonic:
            createState.step = .confirm
            createState.error = nil

        case .confirm:
            createState.step = .done
            createState.error = nil

        case .done:
            break
        }
    }

    func goBackCreateStep() {
        switch createState.step {
        case .pin: createState.step = .name; createState.error = nil
        case .mnemonic: createState.step = .pin; createState.error = nil
        case .confirm: createState.step = .mnemonic; createState.error = nil
        default: break
        }
    }

    private func doCreateWallet() {
        createState.isCreating = true
        createState.error = nil

        let name = createState.walletName
        let pin = createState.pin

        walletCoreRepository.createWallet(name: name, pin: pin, wordCount: 12) { [weak self] result, error in
            DispatchQueue.main.async {
                guard let self = self else { return }
                if let error = error {
                    self.createState.isCreating = false
                    self.createState.error = error.localizedDescription
                    return
                }
                guard let walletInfo = result else {
                    self.createState.isCreating = false
                    self.createState.error = "Failed to create wallet"
                    return
                }

                // Export mnemonic for backup display
                self.walletCoreRepository.exportMnemonic(walletId: walletInfo.id, pin: pin) { [weak self] mnResult, mnError in
                    DispatchQueue.main.async {
                        guard let self = self else { return }
                        if let mnemonic = mnResult {
                            self.createState.mnemonic = mnemonic.components(separatedBy: " ")
                            self.createState.isCreating = false
                            self.createState.step = .mnemonic
                        } else {
                            self.createState.isCreating = false
                            self.createState.isCreated = true
                            self.createState.step = .done
                            self.createState.mnemonic = ["(mnemonic secured)"]
                        }
                    }
                }
            }
        }
    }

    func resetCreate() {
        createState = CreateWalletState()
    }

    // MARK: Import wallet

    func setImportWalletName(_ name: String) {
        importState.walletName = name
        importState.error = nil
    }

    func setImportPin(_ pin: String) {
        importState.pin = pin
        importState.error = nil
    }

    func setImportConfirmPin(_ pin: String) {
        importState.confirmPin = pin
        importState.error = nil
    }

    func setMnemonicInput(_ mnemonic: String) {
        importState.mnemonicInput = mnemonic
        importState.error = nil
    }

    func proceedImportStep() {
        switch importState.step {
        case .name:
            guard !importState.walletName.trimmingCharacters(in: .whitespaces).isEmpty else {
                importState.error = "Wallet name is required"
                return
            }
            importState.step = .pin
            importState.error = nil

        case .pin:
            guard importState.pin.count >= 4 else {
                importState.error = "PIN must be at least 4 digits"
                return
            }
            guard importState.pin == importState.confirmPin else {
                importState.error = "PINs do not match"
                return
            }
            importState.step = .mnemonic
            importState.error = nil

        case .mnemonic:
            doImportWallet()

        case .done:
            break
        }
    }

    func goBackImportStep() {
        switch importState.step {
        case .pin: importState.step = .name; importState.error = nil
        case .mnemonic: importState.step = .pin; importState.error = nil
        default: break
        }
    }

    private func doImportWallet() {
        let words = importState.mnemonicInput
            .trimmingCharacters(in: .whitespacesAndNewlines)
            .components(separatedBy: .whitespaces)
            .filter { !$0.isEmpty }

        guard words.count == 12 || words.count == 24 else {
            importState.error = "Enter 12 or 24 mnemonic words"
            return
        }

        importState.isImporting = true
        importState.error = nil

        let mnemonic = importState.mnemonicInput.trimmingCharacters(in: .whitespacesAndNewlines)
        let name = importState.walletName
        let pin = importState.pin

        walletCoreRepository.importFromMnemonic(mnemonic: mnemonic, name: name, pin: pin) { [weak self] result, error in
            DispatchQueue.main.async {
                guard let self = self else { return }
                if let error = error {
                    self.importState.isImporting = false
                    self.importState.error = error.localizedDescription
                } else if result != nil {
                    self.importState.isImporting = false
                    self.importState.isImported = true
                    self.importState.step = .done
                } else {
                    self.importState.isImporting = false
                    self.importState.error = "Import failed"
                }
            }
        }
    }

    func resetImport() {
        importState = ImportWalletState()
    }
}
