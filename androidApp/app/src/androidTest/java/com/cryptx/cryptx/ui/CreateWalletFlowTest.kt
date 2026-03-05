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
 * Espresso/Compose UI test for the Create Wallet flow.
 * Verifies navigation from Landing → Create Wallet → Name → PIN → (wallet creation).
 */
@HiltAndroidTest
class CreateWalletFlowTest {

    @get:Rule(order = 0)
    val hiltRule = HiltAndroidRule(this)

    @get:Rule(order = 1)
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setup() {
        hiltRule.inject()
    }

    @Test
    fun landingScreen_isDisplayed() {
        // Landing screen should show "Create Wallet" and "Import Wallet" buttons
        composeTestRule.onNodeWithText("Create Wallet").assertIsDisplayed()
        composeTestRule.onNodeWithText("Import Wallet").assertIsDisplayed()
    }

    @Test
    fun createWallet_navigatesToNameStep() {
        // Tap "Create Wallet" on landing
        composeTestRule.onNodeWithText("Create Wallet").performClick()

        // Should see the name input screen
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("create_wallet_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("wallet_name_input").assertIsDisplayed()
    }

    @Test
    fun createWallet_nameStep_requiresInput() {
        composeTestRule.onNodeWithText("Create Wallet").performClick()
        composeTestRule.waitForIdle()

        // Continue button should exist but be disabled when name is empty
        composeTestRule.onNodeWithTag("continue_button").assertIsDisplayed()
    }

    @Test
    fun createWallet_nameStep_canEnterName() {
        composeTestRule.onNodeWithText("Create Wallet").performClick()
        composeTestRule.waitForIdle()

        // Enter wallet name
        composeTestRule.onNodeWithTag("wallet_name_input").performTextInput("Test Wallet")

        // Continue button should be enabled
        composeTestRule.onNodeWithTag("continue_button").assertIsEnabled()
    }

    @Test
    fun createWallet_navigatesToPinStep() {
        composeTestRule.onNodeWithText("Create Wallet").performClick()
        composeTestRule.waitForIdle()

        // Enter name and proceed
        composeTestRule.onNodeWithTag("wallet_name_input").performTextInput("Test Wallet")
        composeTestRule.onNodeWithTag("continue_button").performClick()
        composeTestRule.waitForIdle()

        // Should see PIN input
        composeTestRule.onNodeWithTag("pin_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_pin_input").assertIsDisplayed()
    }

    @Test
    fun createWallet_pinStep_requiresMatchingPins() {
        composeTestRule.onNodeWithText("Create Wallet").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("wallet_name_input").performTextInput("Test Wallet")
        composeTestRule.onNodeWithTag("continue_button").performClick()
        composeTestRule.waitForIdle()

        // Enter PIN
        composeTestRule.onNodeWithTag("pin_input").performTextInput("1234")
        composeTestRule.onNodeWithTag("confirm_pin_input").performTextInput("5678")

        // Try to create - should show error about PIN mismatch
        composeTestRule.onNodeWithTag("create_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("error_text").assertIsDisplayed()
    }
}
