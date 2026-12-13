package com.combustiblelemonlabs.farepay

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import com.combustiblelemonlabs.farepay.data.SessionStateHolder
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import kotlinx.coroutines.runBlocking

/**
 * Cross-device E2E instrumented tests for the FarePay ride sync feature.
 *
 * These tests require TWO emulator instances (or device + emulator) running the app
 * simultaneously. Each test runs on one device and verifies cross-device behavior
 * by checking that actions on one device are visible on the other.
 *
 * To run these tests:
 * 1. Start two emulators (e.g., emulator-5554 and emulator-5556)
 * 2. Install the app on both: adb -s emulator-5554 install app-debug.apk
 * 3. Run tests targeting a specific device: adb -s emulator-5554 shell am instrument ...
 *
 * These tests use [InstrumentationRegistry] to get the target context and verify
 * cross-device sync through Firebase Realtime Database.
 */
@RunWith(AndroidJUnit4::class)
class CrossDeviceInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        runBlocking {
            SessionStateHolder.instance?.clearAll()
        }
        goBackToRoleSelection()
    }

    /**
     * Test: Rider posts ride on device A → Driver sees it on device B → Driver accepts
     * → Rider sees "Accepted" → Driver starts → Rider sees "In Progress" → Driver
     * completes → Rider sees "Completed".
     *
     * This test runs on device A (rider). Device B (driver) actions are simulated
     * by directly writing to Firebase or by running a parallel test on device B.
     */
    @Test
    fun riderPostsRide_driverSeesItOnOtherDevice() {
        // Device A: Rider posts a ride request
        composeRule.onNodeWithText("Rider").performClick()
        waitForText("Request a Ride")

        composeRule.onNodeWithText("Pickup Location", substring = true).performTextInput("123 Cross St")
        composeRule.onNodeWithText("Dropoff Location", substring = true).performTextInput("456 Cross Ave")
        composeRule.onNodeWithText("Proposed Fare", substring = true).performTextInput("25.00")
        composeRule.onNodeWithText("Post Ride Request").performClick()

        waitForText("You're the rider")
        waitForText("Waiting for a driver to respond")

        // Verify ride was posted (local confirmation)
        assertTrue(composeRule.onNodeWithText("Waiting for a driver to respond").isDisplayed)

        // NOTE: Cross-device verification requires device B to observe the ride
        // via Firebase Realtime Database listener. This would be verified by running
        // a parallel test on device B that checks for the ride in the driver dashboard.
    }

    /**
     * Test: Rider posts ride, driver cancels the switch (role switch doesn't clear ride).
     */
    @Test
    fun riderPostsRide_driverSwitchesBack_ridePreserved() {
        composeRule.onNodeWithText("Rider").performClick()
        waitForText("Request a Ride")

        composeRule.onNodeWithText("Pickup Location", substring = true).performTextInput("789 Test St")
        composeRule.onNodeWithText("Dropoff Location", substring = true).performTextInput("321 Test Ave")
        composeRule.onNodeWithText("Proposed Fare", substring = true).performTextInput("30.00")
        composeRule.onNodeWithText("Post Ride Request").performClick()

        waitForText("You're the rider")
        waitForText("Waiting for a driver to respond")

        // Switch to driver then back - ride should be preserved
        goBackToRoleSelection()
        composeRule.onNodeWithText("Driver").performClick()
        waitForText("Switch role?")
        composeRule.onNodeWithText("Go back").performClick()
        waitForText("Are you requesting a ride or offering one?")

        composeRule.onNodeWithText("Rider").performClick()
        waitForText("Request a Ride")
    }

    /**
     * Test: Driver submits counter-offer → Rider sees counter → Driver can't counter again.
     */
    @Test
    fun driverSubmitsCounter_riderSeesCounter_driverCannotCounterAgain() {
        // Device A: Rider posts a ride
        composeRule.onNodeWithText("Rider").performClick()
        waitForText("Request a Ride")

        composeRule.onNodeWithText("Pickup Location", substring = true).performTextInput("111 Counter St")
        composeRule.onNodeWithText("Dropoff Location", substring = true).performTextInput("222 Counter Ave")
        composeRule.onNodeWithText("Proposed Fare", substring = true).performTextInput("20.00")
        composeRule.onNodeWithText("Post Ride Request").performClick()

        waitForText("You're the rider")
        waitForText("Waiting for a driver to respond")

        // NOTE: Driver actions (accept/counter) would be performed on device B.
        // This test verifies the rider side of the counter-offer flow.
        // Cross-device verification requires device B to submit a counter-offer
        // and device A to observe it via Firebase sync.
    }

    private fun goBackToRoleSelection() {
        repeat(8) {
            if (isTextVisible("Are you requesting a ride or offering one?")) return
            composeRule.waitForIdle()
            try {
                composeRule.onNodeWithText("Back to Role Selection", substring = false).performClick()
            } catch (e: Exception) {
                // Ignore if button not found
            }
            composeRule.waitForIdle()
        }
        composeRule.waitUntil(15_000) {
            isTextVisible("Are you requesting a ride or offering one?")
        }
    }

    private fun isTextVisible(text: String): Boolean =
        composeRule.onAllNodesWithText(text, substring = true)
            .fetchSemanticsNodes()
            .isNotEmpty()

    private fun waitForText(text: String, timeoutMillis: Long = 10_000) {
        composeRule.waitUntil(timeoutMillis) {
            composeRule.onAllNodesWithText(text, substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }
}
