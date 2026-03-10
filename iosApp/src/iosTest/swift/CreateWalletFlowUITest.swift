import XCTest

/// UI tests for the Create Wallet flow.
/// Verifies: Landing → Create Wallet → Name → PIN → Mnemonic → Confirm → Dashboard.
final class CreateWalletFlowUITest: XCTestCase {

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

    func testLandingScreenDisplaysCreateAndImportButtons() throws {
        // Landing screen should show the CryptX logo and two buttons
        let createButton = app.buttons["Create Wallet"]
        let importButton = app.buttons["Import Wallet"]

        XCTAssertTrue(createButton.waitForExistence(timeout: 5),
                       "Create Wallet button should be visible on landing")
        XCTAssertTrue(importButton.exists,
                       "Import Wallet button should be visible on landing")
    }

    func testCreateWalletNameStep() throws {
        // Tap Create Wallet
        app.buttons["Create Wallet"].tap()

        // Name step should appear
        let nameField = app.textFields.firstMatch
        XCTAssertTrue(nameField.waitForExistence(timeout: 5),
                       "Wallet name text field should appear")

        // Enter a wallet name
        nameField.tap()
        nameField.typeText("My Wallet")

        // Continue button
        let continueBtn = app.buttons["Continue"]
        XCTAssertTrue(continueBtn.exists, "Continue button should be visible")
        continueBtn.tap()
    }

    func testCreateWalletPinStep() throws {
        // Navigate to PIN step
        navigateToCreatePinStep()

        // Should see PIN fields
        let secureFields = app.secureTextFields
        XCTAssertTrue(secureFields.count >= 2,
                       "Should have at least 2 PIN fields (PIN + Confirm)")
    }

    func testCreateWalletFullFlow() throws {
        // Step 1: Tap Create Wallet
        app.buttons["Create Wallet"].tap()

        // Step 2: Enter name
        let nameField = app.textFields.firstMatch
        XCTAssertTrue(nameField.waitForExistence(timeout: 5))
        nameField.tap()
        nameField.typeText("Test Wallet")
        app.buttons["Continue"].tap()

        // Step 3: Enter PIN
        let pinFields = app.secureTextFields
        if pinFields.count >= 2 {
            pinFields.element(boundBy: 0).tap()
            pinFields.element(boundBy: 0).typeText("1234")
            pinFields.element(boundBy: 1).tap()
            pinFields.element(boundBy: 1).typeText("1234")
        }

        let createBtn = app.buttons["Create Wallet"]
        if createBtn.waitForExistence(timeout: 3) {
            createBtn.tap()
        }

        // Step 4: Mnemonic should appear (or done step)
        let savedBtn = app.buttons["I've saved it"]
        let doneBtn = app.buttons["Go to Dashboard"]

        if savedBtn.waitForExistence(timeout: 10) {
            savedBtn.tap()

            // Step 5: Confirm step
            let confirmBtn = app.buttons["Confirm & Finish"]
            if confirmBtn.waitForExistence(timeout: 5) {
                confirmBtn.tap()
            }
        }

        // Step 6: Done — should see "Go to Dashboard"
        if doneBtn.waitForExistence(timeout: 10) {
            doneBtn.tap()
        }

        // Should arrive at dashboard (Holdings text visible)
        let holdingsText = app.staticTexts["Holdings"]
        XCTAssertTrue(holdingsText.waitForExistence(timeout: 5),
                       "Should navigate to Dashboard after wallet creation")
    }

    // MARK: - Helpers

    private func navigateToCreatePinStep() {
        app.buttons["Create Wallet"].tap()
        let nameField = app.textFields.firstMatch
        _ = nameField.waitForExistence(timeout: 5)
        nameField.tap()
        nameField.typeText("Test Wallet")
        app.buttons["Continue"].tap()
    }
}
