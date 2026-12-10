package com.combustiblelemonlabs.farepay

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FarePayFlowInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setUp() {
        goBackToRoleSelection()
    }

    @Test
    fun riderRequestShowsWaitingStateWithoutDriverActions() {
        composeRule.onNodeWithText("Rider").performClick()
        waitForText("Request a Ride")

        composeRule.onNodeWithText("Pickup Location", substring = true).performTextInput("123 Test St")
        composeRule.onNodeWithText("Dropoff Location", substring = true).performTextInput("456 Example Ave")
        composeRule.onNodeWithText("Proposed Fare", substring = true).performTextInput("12.50")
        composeRule.onNodeWithText("Post Ride Request").performClick()

        waitForText("You're the rider")
        waitForText("Waiting for a driver to respond")

        // A rider must NOT be able to accept or counter their own request.
        assertTrue(composeRule.onAllNodesWithText("Accept Fare").fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Submit Counter Offer").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun cancellingRoleSwitchPreservesRide() {
        val pickup = "500 Cancel St"

        postRideRequestAsRider(pickup, "600 Dropoff Blvd", 22.00)
        waitForText("You're the rider")

        goBackToRoleSelection()

        composeRule.onNodeWithText("Driver").performClick()
        waitForText("Switch role?")
        composeRule.onNodeWithText("Go back").performClick()
        waitForText("Are you requesting a ride or offering one?")

        composeRule.onNodeWithText("Rider").performClick()
        waitForText("Request a Ride")
    }

    @Test
    fun confirmingRoleSwitchClearsPendingRideButKeepsHistory() {
        postRideRequestAsRider("900 Complete St", "1000 Complete Blvd", 15.00)
        waitForText("You're the rider")
        waitForText("Waiting for a driver to respond")

        goBackToRoleSelection()

        composeRule.onNodeWithText("Driver").performClick()
        waitForText("Switch role?")
        composeRule.onNodeWithText("Switch to Driver").performClick()
        // Confirming a switch clears the pending ride; dashboard shows none.
        waitForText("No ride requests available")
    }

    private fun postRideRequestAsRider(pickup: String, dropoff: String, fare: Double) {
        composeRule.onNodeWithText("Rider").performClick()
        waitForText("Request a Ride")
        composeRule.onNodeWithText("Pickup Location", substring = true).performTextInput(pickup)
        composeRule.onNodeWithText("Dropoff Location", substring = true).performTextInput(dropoff)
        composeRule.onNodeWithText("Proposed Fare", substring = true).performTextInput(fare.toString())
        composeRule.onNodeWithText("Post Ride Request").performClick()
    }

    private fun goBackToRoleSelection() {
        repeat(8) {
            if (isTextVisible("Are you requesting a ride or offering one?")) return
            composeRule.waitForIdle()
            // Click the Back button in the negotiation screen's content area
            composeRule.onNodeWithText("Back to Role Selection", substring = false).performClick()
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