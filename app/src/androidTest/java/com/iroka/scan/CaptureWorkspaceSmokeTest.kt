package com.iroka.scan

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class CaptureWorkspaceSmokeTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    private fun enterWorkspace() {
        val onboardingTitle = rule.onAllNodesWithText(
            "A clearer way to scan",
            useUnmergedTree = true,
        )
        val skipButton = rule.onAllNodesWithText("Skip", useUnmergedTree = true)
        val homeTitle = rule.onAllNodesWithText(
            "Everything in one clear place.",
            useUnmergedTree = true,
        )

        rule.waitUntil(timeoutMillis = 30_000) {
            onboardingTitle.fetchSemanticsNodes().isNotEmpty() ||
                homeTitle.fetchSemanticsNodes().isNotEmpty()
        }
        if (skipButton.fetchSemanticsNodes().isNotEmpty()) {
            rule.onNodeWithText("Skip", useUnmergedTree = true).performClick()
        }
        rule.waitUntil(timeoutMillis = 15_000) {
            homeTitle.fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun appShellLaunchesAndShowsHomeWorkspace() {
        enterWorkspace()
        rule.onNodeWithText("Everything in one clear place.", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithText("Open scan workspace", useUnmergedTree = true).assertIsDisplayed()
    }
}
