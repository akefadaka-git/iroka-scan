package com.iroka.scan

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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

    @Test
    fun launchShowsWorkspaceInsteadOfPlaceholder() {
        composeRule.onNodeWithText("IROKA SCAN").assertIsDisplayed()
        composeRule.onNodeWithText("Everything in one clear place.").assertIsDisplayed()
        composeRule.onNodeWithText("Open scan workspace").assertIsDisplayed()
    }

    @Test
    fun scanActionNavigatesToScanWorkspace() {
        composeRule.onNodeWithText("Scan document").performClick()
        composeRule.onNodeWithText("Scan workspace").assertIsDisplayed()
        composeRule.onNodeWithText("Camera capture — not enabled yet").assertIsDisplayed()
    }
}
