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
        val onboardingTitle = composeRule.onAllNodesWithText(
            "A clearer way to scan",
            useUnmergedTree = true,
        )
        val skipButton = composeRule.onAllNodesWithText("Skip", useUnmergedTree = true)
        val homeTitle = composeRule.onAllNodesWithText(
            "Everything in one clear place.",
            useUnmergedTree = true,
        )

        composeRule.waitUntil(timeoutMillis = 30_000) {
            onboardingTitle.fetchSemanticsNodes().isNotEmpty() ||
                homeTitle.fetchSemanticsNodes().isNotEmpty()
        }
        if (skipButton.fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Skip", useUnmergedTree = true).performClick()
        }
        composeRule.waitUntil(timeoutMillis = 15_000) {
            homeTitle.fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun launchShowsWorkspaceInsteadOfPlaceholder() {
        enterWorkspace()
        composeRule.onNodeWithText("IROKA SCAN", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Everything in one clear place.", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Open scan workspace", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun scanActionNavigatesToSmartCaptureWorkspace() {
        enterWorkspace()
        composeRule.onNodeWithText("Open scan workspace", useUnmergedTree = true).performClick()
        composeRule.onNodeWithText("Smart document capture", useUnmergedTree = true).assertIsDisplayed()
    }
}
