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
        val skipButton = rule.onAllNodesWithText("Skip", useUnmergedTree = true)
        val homeTitle = rule.onAllNodesWithText(
            "Everything in one clear place.",
            useUnmergedTree = true,
        )

        // Wait for an actionable onboarding control or completed home state.
        // The onboarding title may render before its controls on a cold emulator.
        rule.waitUntil(timeoutMillis = 90_000) {
            skipButton.fetchSemanticsNodes().isNotEmpty() ||
                homeTitle.fetchSemanticsNodes().isNotEmpty()
        }
        if (skipButton.fetchSemanticsNodes().isNotEmpty()) {
            rule.onNodeWithText("Skip", useUnmergedTree = true).performClick()
        }
        rule.waitUntil(timeoutMillis = 60_000) {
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
