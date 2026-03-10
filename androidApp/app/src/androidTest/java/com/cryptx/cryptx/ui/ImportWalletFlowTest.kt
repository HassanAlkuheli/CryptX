package com.cryptx.cryptx.ui

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.cryptx.cryptx.MainActivity
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Espresso/Compose UI test for the Import Wallet flow.
 * Verifies navigation from Landing → Import Wallet → Name → PIN → Mnemonic.
 */
@HiltAndroidTest
class ImportWalletFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setup() {
        hiltRule.inject()
    }

    @Test
    fun importWallet_navigatesToNameStep() {
        composeTestRule.onNodeWithText("Import Wallet").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("import_wallet_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("import_wallet_name_input").assertIsDisplayed()
    }

    @Test
    fun importWallet_nameStep_canEnterName() {
        composeTestRule.onNodeWithText("Import Wallet").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("import_wallet_name_input").performTextInput("Imported Wallet")
        composeTestRule.onNodeWithTag("continue_button").assertIsEnabled()
    }

    @Test
    fun importWallet_navigatesToPinStep() {
        composeTestRule.onNodeWithText("Import Wallet").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("import_wallet_name_input").performTextInput("Imported Wallet")
        composeTestRule.onNodeWithTag("continue_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pin_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_pin_input").assertIsDisplayed()
    }

    @Test
    fun importWallet_navigatesToMnemonicStep() {
        composeTestRule.onNodeWithText("Import Wallet").performClick()
        composeTestRule.waitForIdle()

        // Name step
        composeTestRule.onNodeWithTag("import_wallet_name_input").performTextInput("Imported Wallet")
        composeTestRule.onNodeWithTag("continue_button").performClick()
        composeTestRule.waitForIdle()

        // PIN step
        composeTestRule.onNodeWithTag("pin_input").performTextInput("1234")
        composeTestRule.onNodeWithTag("confirm_pin_input").performTextInput("1234")
        composeTestRule.onNodeWithTag("continue_button").performClick()
        composeTestRule.waitForIdle()

        // Should show mnemonic input
        composeTestRule.onNodeWithTag("mnemonic_input").assertIsDisplayed()
    }

    @Test
    fun importWallet_mnemonicStep_showsWordCount() {
        composeTestRule.onNodeWithText("Import Wallet").performClick()
        composeTestRule.waitForIdle()

        // Name step
        composeTestRule.onNodeWithTag("import_wallet_name_input").performTextInput("Imported Wallet")
        composeTestRule.onNodeWithTag("continue_button").performClick()
        composeTestRule.waitForIdle()

        // PIN step
        composeTestRule.onNodeWithTag("pin_input").performTextInput("1234")
        composeTestRule.onNodeWithTag("confirm_pin_input").performTextInput("1234")
        composeTestRule.onNodeWithTag("continue_button").performClick()
        composeTestRule.waitForIdle()

        // Enter some words
        composeTestRule.onNodeWithTag("mnemonic_input")
            .performTextInput("abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about")

        // Should show "12 words entered"
        composeTestRule.onNodeWithText("12 words entered").assertIsDisplayed()
    }

    @Test
    fun importWallet_mnemonicStep_importButtonEnabled() {
        composeTestRule.onNodeWithText("Import Wallet").performClick()
        composeTestRule.waitForIdle()

        // Name step
        composeTestRule.onNodeWithTag("import_wallet_name_input").performTextInput("Imported Wallet")
        composeTestRule.onNodeWithTag("continue_button").performClick()
        composeTestRule.waitForIdle()

        // PIN step
        composeTestRule.onNodeWithTag("pin_input").performTextInput("1234")
        composeTestRule.onNodeWithTag("confirm_pin_input").performTextInput("1234")
        composeTestRule.onNodeWithTag("continue_button").performClick()
        composeTestRule.waitForIdle()

        // Enter 12 words
        composeTestRule.onNodeWithTag("mnemonic_input")
            .performTextInput("abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon abandon about")

        // Import button should be enabled
        composeTestRule.onNodeWithTag("import_button").assertIsEnabled()
    }
}
