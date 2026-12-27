package com.iroka.scan

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.ActivityTestRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertExists

@RunWith(AndroidJUnit4::class)
class CaptureWorkspaceSmokeTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Test fun appShellLaunchesAndShowsHomeWorkspace() {
        rule.onNodeWithText("Everything in one clear place.").assertExists()
    }
}
