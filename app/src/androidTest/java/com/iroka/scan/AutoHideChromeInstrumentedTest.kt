package com.iroka.scan

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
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
        // Start the LaunchedEffect timer on a known Compose frame before measuring inactivity.
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeBy(351L, ignoreFrameDuration = true)
        rule.waitForIdle()
        assertTrue(
            rule.onAllNodesWithText("chrome-visible").fetchSemanticsNodes().isEmpty()
        )

        // Exercise the real pointer observer; do not call onActivity directly.
        rule.onNodeWithText("tap-content").performTouchInput { click() }
        rule.onNodeWithText("chrome-visible").assertIsDisplayed()
        // activityCount restarts the timer; establish its first frame before advancing time.
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeBy(351L, ignoreFrameDuration = true)
        rule.waitForIdle()
        assertTrue(
            rule.onAllNodesWithText("chrome-visible").fetchSemanticsNodes().isEmpty()
        )
    }
}
