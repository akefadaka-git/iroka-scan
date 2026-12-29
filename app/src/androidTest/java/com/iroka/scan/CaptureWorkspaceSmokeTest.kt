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
        rule.waitUntil(timeoutMillis = 10_000) {
            rule.onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty() ||
                rule.onAllNodesWithText("Everything in one clear place.").fetchSemanticsNodes().isNotEmpty()
        }
        if (rule.onAllNodesWithText("Skip").fetchSemanticsNodes().isNotEmpty()) {
            rule.onNodeWithText("Skip").performClick()
        }
        rule.waitUntil(timeoutMillis = 5_000) {
            rule.onAllNodesWithText("Everything in one clear place.").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun appShellLaunchesAndShowsHomeWorkspace() {
        enterWorkspace()
        rule.onNodeWithText("Everything in one clear place.").assertIsDisplayed()
        rule.onNodeWithText("Open scan workspace").assertIsDisplayed()
    }
}
