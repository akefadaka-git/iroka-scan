package com.iroka.scan

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import com.iroka.scan.ui.observeAutoHideChrome
import com.iroka.scan.ui.rememberAutoHideChrome
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AutoHideChromeInstrumentedTest {
    @get:Rule
    val rule = createComposeRule()

    private fun advanceUntilHidden(text: String) {
        // Compose clock predicates execute on the UI thread, where semantics
        // synchronization is forbidden. Advance the virtual clock in bounded
        // increments, then inspect semantics from the test thread.
        var elapsedMillis = 0L
        while (
            rule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() &&
            elapsedMillis < 1_000L
        ) {
            rule.mainClock.advanceTimeBy(50L)
            elapsedMillis += 50L
        }
        rule.waitForIdle()
        assertTrue(
            "Expected '$text' to disappear within 1,000 ms of virtual time",
            rule.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun timerOnlyHidesChromeAfterTimeoutWhenFramesAdvanceNormally() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val chrome = rememberAutoHideChrome(timeoutMillis = 350L)
            if (chrome.visible) Text("timer-only-chrome-visible")
        }

        rule.onNodeWithText("timer-only-chrome-visible").assertIsDisplayed()
        // Commit composition, then deliver the initial withFrameNanos timestamp.
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeByFrame()
        // Advance through ordinary frame callbacks rather than a single clock jump.
        rule.mainClock.advanceTimeBy(400L)
        rule.waitForIdle()

        assertTrue(
            rule.onAllNodesWithText("timer-only-chrome-visible")
                .fetchSemanticsNodes().isEmpty()
        )
    }

    @Test
    fun chromeHidesAfterInactivityAndReturnsOnContentTap() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            val chrome = rememberAutoHideChrome(timeoutMillis = 350L)
            Box(Modifier.fillMaxSize().observeAutoHideChrome(chrome.onActivity)) {
                if (chrome.visible) Text("chrome-visible")
                Box(Modifier.fillMaxSize().clickable { }) {
                    Text("tap-content")
                }
            }
        }

        rule.onNodeWithText("chrome-visible").assertIsDisplayed()
        // Commit composition and allow the launched timeout and pointer observer
        // to enter their frame/event scopes before advancing virtual time.
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeByFrame()
        advanceUntilHidden("chrome-visible")
        assertTrue(
            rule.onAllNodesWithText("chrome-visible").fetchSemanticsNodes().isEmpty()
        )

        // Exercise the real pointer observer; do not call onActivity directly.
        rule.onNodeWithText("tap-content").performTouchInput { click() }
        rule.waitForIdle()
        rule.onNodeWithText("chrome-visible").assertIsDisplayed()

        // The observed press restarts LaunchedEffect. Advance until that restarted
        // timeout hides chrome again, rather than assuming a fixed start frame.
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeByFrame()
        advanceUntilHidden("chrome-visible")
        assertTrue(
            rule.onAllNodesWithText("chrome-visible").fetchSemanticsNodes().isEmpty()
        )
    }
}
