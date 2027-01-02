package com.iroka.scan

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppShellInstrumentedTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    private fun enterWorkspace() {
        val skipButton = composeRule.onAllNodesWithText("Skip", useUnmergedTree = true)
        val homeTitle = composeRule.onAllNodesWithText(
            "Everything in one clear place.",
            useUnmergedTree = true,
        )

        // The emulator can be heavily loaded on a cold start. Wait for an actionable
        // onboarding control or the already-completed home state, not an intermediate
        // splash/onboarding title that can appear before the controls are composed.
        composeRule.waitUntil(timeoutMillis = 90_000) {
            skipButton.fetchSemanticsNodes().isNotEmpty() ||
                homeTitle.fetchSemanticsNodes().isNotEmpty()
        }
        if (skipButton.fetchSemanticsNodes().isNotEmpty()) {
            composeRule.onNodeWithText("Skip", useUnmergedTree = true).performClick()
        }
        composeRule.waitUntil(timeoutMillis = 60_000) {
            homeTitle.fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun launchShowsWorkspaceInsteadOfPlaceholder() {
        enterWorkspace()
        // The brand label is intentionally present in more than one launch/home
        // surface; assert the unique workspace content instead of a non-unique label.
        composeRule.onNodeWithText(
            "Everything in one clear place.",
            useUnmergedTree = true,
        ).assertIsDisplayed()
        composeRule.onNodeWithText("Open scan workspace", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Docs", useUnmergedTree = true).assertIsDisplayed()
        // Both the app-bar and drawer brand marks are intentional. The drawer is
        // off-screen while closed, but remains composed and accessible in the tree.
        val brandMarks = composeRule.onAllNodesWithContentDescription("IROKA SCAN logo")
        brandMarks.assertCountEquals(2)
        brandMarks[0].assertIsDisplayed()
    }

    @Test
    fun floatingScanActionDoesNotCoverHomeContent() {
        enterWorkspace()
        // Home uses LazyColumn, so first bring the StatusPanel item into composition
        // through its title before querying the body text inside that item.
        composeRule.onNodeWithTag("home.content").performScrollToNode(
            hasText("IROKA SCAN is designed offline-first. Optional connected intelligence will remain under your control."),
        )
        val statusTitle = composeRule.onNodeWithText(
            "Built around local control",
            useUnmergedTree = true,
        )
        statusTitle.assertIsDisplayed()

        val statusText = composeRule.onNodeWithText(
            "IROKA SCAN is designed offline-first. Optional connected intelligence will remain under your control.",
            useUnmergedTree = true,
        )
        statusText.assertIsDisplayed()
        val statusBounds = statusText.fetchSemanticsNode().boundsInRoot
        val scanActionBounds = composeRule.onNodeWithText(
            "Scan document",
            useUnmergedTree = true,
        ).fetchSemanticsNode().boundsInRoot

        val overlaps = statusBounds.left < scanActionBounds.right &&
            statusBounds.right > scanActionBounds.left &&
            statusBounds.top < scanActionBounds.bottom &&
            statusBounds.bottom > scanActionBounds.top
        assertFalse(
            "The reserved Scan action area overlaps Home content: content=$statusBounds, action=$scanActionBounds",
            overlaps,
        )
    }

    @Test
    fun scanActionNavigatesToSmartCaptureWorkspace() {
        enterWorkspace()
        composeRule.onNodeWithText("Open scan workspace", useUnmergedTree = true).performClick()
        val cameraBrand = composeRule.onAllNodesWithText("IROKA SCAN", useUnmergedTree = true)
        val permissionPrompt = composeRule.onAllNodesWithText("Camera access is off", useUnmergedTree = true)
        composeRule.waitUntil(timeoutMillis = 30_000) {
            cameraBrand.fetchSemanticsNodes().isNotEmpty() ||
                permissionPrompt.fetchSemanticsNodes().isNotEmpty()
        }
        if (permissionPrompt.fetchSemanticsNodes().isNotEmpty()) {
            permissionPrompt[0].assertIsDisplayed()
        } else {
            cameraBrand[0].assertIsDisplayed()
        }

        // The scan route takes over the viewport; the app shell returns on Back.
        composeRule.onAllNodesWithContentDescription("Open navigation menu").assertCountEquals(0)
        composeRule.runOnIdle { composeRule.activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.onNodeWithContentDescription("Open navigation menu").assertIsDisplayed()
    }
}
