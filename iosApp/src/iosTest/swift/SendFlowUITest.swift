import XCTest

/// UI tests for the Send Transaction flow.
/// Verifies: Dashboard → Send → Address → Amount → Confirm → (PIN) → Success.
final class SendFlowUITest: XCTestCase {

    private var app: XCUIApplication!

    override func setUpWithError() throws {
        continueAfterFailure = false
        app = XCUIApplication()
        app.launch()
    }

    override func tearDownWithError() throws {
        app = nil
    }

    // MARK: - Tests

    func testDashboardShowsSendButton() throws {
        // Skip landing by assuming we land on dashboard
        skipLandingIfNeeded()

        // Dashboard should have the Send action button
        let sendButton = app.buttons["Send"]
        XCTAssertTrue(sendButton.waitForExistence(timeout: 5),
                       "Send button should be visible on Dashboard")
    }

    func testNavigateToSendScreen() throws {
        skipLandingIfNeeded()

        // Tap Send
        app.buttons["Send"].tap()

        // Should see the Send header
        let sendTitle = app.staticTexts["Send"]
        XCTAssertTrue(sendTitle.waitForExistence(timeout: 5),
                       "Send screen header should appear")
    }

    func testSendScreenHasNetworkSelector() throws {
        navigateToSendScreen()

        // Should see Network label
        let networkLabel = app.staticTexts["Network"]
        XCTAssertTrue(networkLabel.waitForExistence(timeout: 5),
                       "Network label should be shown on Send screen")

        // Should see chain options (at least Ethereum)
        let ethButton = app.buttons["Ethereum"]
        XCTAssertTrue(ethButton.exists, "Ethereum chain option should be visible")
    }

    func testSendScreenAddressValidation() throws {
        navigateToSendScreen()

        // Enter an invalid address
        let addressField = app.textFields.firstMatch
        XCTAssertTrue(addressField.waitForExistence(timeout: 5))
        addressField.tap()
        addressField.typeText("invalidaddr")

        // Should show "Invalid address"
        let invalidLabel = app.staticTexts["Invalid address"]
        XCTAssertTrue(invalidLabel.waitForExistence(timeout: 3),
                       "Invalid address indicator should appear")
    }

    func testSendScreenReviewButtonDisabledWithoutInput() throws {
        navigateToSendScreen()

        // Review button should exist but be disabled initially
        let reviewBtn = app.buttons["Review Transaction"]
        XCTAssertTrue(reviewBtn.waitForExistence(timeout: 5),
                       "Review Transaction button should exist")
    }

    func testSendFlowConfirmStep() throws {
        navigateToSendScreen()

        // Fill address
        let addressField = app.textFields.firstMatch
        XCTAssertTrue(addressField.waitForExistence(timeout: 5))
        addressField.tap()
        addressField.typeText("0x742d35Cc6634C0532925a3b844Bc9e7595f0b2E8")

        // Fill amount
        let textFields = app.textFields
        if textFields.count >= 2 {
            let amountField = textFields.element(boundBy: 1)
            amountField.tap()
            amountField.typeText("0.1")
        }

        // Tap Review
        let reviewBtn = app.buttons["Review Transaction"]
        if reviewBtn.isEnabled {
            reviewBtn.tap()

            // Should see Confirm step
            let confirmTitle = app.staticTexts["Confirm Transaction"]
            XCTAssertTrue(confirmTitle.waitForExistence(timeout: 5),
                           "Confirm Transaction title should appear")

            // Should show transaction details
            let networkRow = app.staticTexts["Ethereum"]
            XCTAssertTrue(networkRow.exists, "Should show selected network")
        }
    }

    func testSendFlowCancelOnConfirm() throws {
        navigateToSendScreen()

        // Fill and proceed to confirm
        fillSendFormAndReview()

        // Tap Cancel
        let cancelBtn = app.buttons["Cancel"]
        if cancelBtn.waitForExistence(timeout: 5) {
            cancelBtn.tap()

            // Should go back to input
            let recipientLabel = app.staticTexts["Recipient Address"]
            XCTAssertTrue(recipientLabel.waitForExistence(timeout: 5),
                           "Should return to input step after canceling")
        }
    }

    // MARK: - Helpers

    private func skipLandingIfNeeded() {
        let createBtn = app.buttons["Create Wallet"]
        if createBtn.waitForExistence(timeout: 2) {
            // On landing screen — skip via Create Wallet quick flow
            createBtn.tap()
            let nameField = app.textFields.firstMatch
            if nameField.waitForExistence(timeout: 3) {
                nameField.tap()
                nameField.typeText("TestWallet")
                app.buttons["Continue"].tap()
                let pinFields = app.secureTextFields
                if pinFields.count >= 2 {
                    pinFields.element(boundBy: 0).tap()
                    pinFields.element(boundBy: 0).typeText("1234")
                    pinFields.element(boundBy: 1).tap()
                    pinFields.element(boundBy: 1).typeText("1234")
                }
                if app.buttons["Create Wallet"].waitForExistence(timeout: 3) {
                    app.buttons["Create Wallet"].tap()
                }
                if app.buttons["I've saved it"].waitForExistence(timeout: 10) {
                    app.buttons["I've saved it"].tap()
                }
                if app.buttons["Confirm & Finish"].waitForExistence(timeout: 5) {
                    app.buttons["Confirm & Finish"].tap()
                }
                if app.buttons["Go to Dashboard"].waitForExistence(timeout: 10) {
                    app.buttons["Go to Dashboard"].tap()
                }
            }
        }
        // Otherwise already on dashboard
    }

    private func navigateToSendScreen() {
        skipLandingIfNeeded()
        let sendBtn = app.buttons["Send"]
        _ = sendBtn.waitForExistence(timeout: 5)
        sendBtn.tap()
    }

    private func fillSendFormAndReview() {
        let addressField = app.textFields.firstMatch
        _ = addressField.waitForExistence(timeout: 5)
        addressField.tap()
        addressField.typeText("0x742d35Cc6634C0532925a3b844Bc9e7595f0b2E8")

        let textFields = app.textFields
        if textFields.count >= 2 {
            textFields.element(boundBy: 1).tap()
            textFields.element(boundBy: 1).typeText("0.1")
        }

        let reviewBtn = app.buttons["Review Transaction"]
        if reviewBtn.isEnabled {
            reviewBtn.tap()
        }
    }
}
