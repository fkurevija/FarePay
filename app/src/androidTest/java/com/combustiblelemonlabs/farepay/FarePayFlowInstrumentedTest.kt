package com.combustiblelemonlabs.farepay

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FarePayFlowInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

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

    private fun waitForText(text: String, timeoutMillis: Long = 10_000) {
        composeRule.waitUntil(timeoutMillis) {
            composeRule.onAllNodesWithText(text, substring = true)
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }
}