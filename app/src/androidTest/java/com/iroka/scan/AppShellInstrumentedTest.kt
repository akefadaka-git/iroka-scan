package com.iroka.scan

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppShellInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun enterWorkspace() {
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty() ||
                composeRule.onAllNodesWithText("Everything in one clear place.").fetchSemanticsNodes().isNotEmpty()
        }
        if (composeRule.onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Skip").performClick()
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("Everything in one clear place.").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun launchShowsWorkspaceInsteadOfPlaceholder() {
        enterWorkspace()
        composeRule.onNodeWithText("IROKA SCAN").assertIsDisplayed()
        composeRule.onNodeWithText("Everything in one clear place.").assertIsDisplayed()
        composeRule.onNodeWithText("Open scan workspace").assertIsDisplayed()
    }

    @Test
    fun scanActionNavigatesToSmartCaptureWorkspace() {
        enterWorkspace()
        composeRule.onNodeWithText("Open scan workspace").performClick()
        composeRule.onNodeWithText("Smart document capture").assertIsDisplayed()
    }
}
