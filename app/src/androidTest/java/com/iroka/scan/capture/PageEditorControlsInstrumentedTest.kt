package com.iroka.scan.capture

import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import org.junit.After
import org.junit.Rule
import org.junit.Test
import java.io.File
import java.io.FileOutputStream

class PageEditorControlsInstrumentedTest {
    @get:Rule val composeRule = createComposeRule()
    private var sourceFile: File? = null

    @After fun cleanUp() { sourceFile?.delete() }

    @Test
    fun editorControlsStayVisibleAndRotateThenResetRenderedImage() {
        val file = File.createTempFile("iroka-editor-source-", ".png")
        sourceFile = file
        val source = Bitmap.createBitmap(64, 96, Bitmap.Config.ARGB_8888)
        FileOutputStream(file).use { source.compress(Bitmap.CompressFormat.PNG, 100, it) }
        source.recycle()

        composeRule.setContent {
            var rotation by remember { mutableIntStateOf(0) }
            MaterialTheme {
                PageEditorEntryScreen(
                    page = CapturedPage(originalPath = file.absolutePath, geometry = null, rotationDegrees = rotation),
                    pageNumber = 1,
                    onBack = {},
                    onRotate = { degrees -> rotation = (rotation + degrees).mod(360) },
                    onResetRotation = { rotation = 0 },
                )
            }
        }
        composeRule.onNodeWithTag("editor.rotate").assertIsDisplayed()
        composeRule.onNodeWithTag("editor.reset").assertIsDisplayed()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithTag("editor.page-image").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("editor.rotate").performClick()
        composeRule.onNodeWithContentDescription("Page 1 image, rotated 90 degrees").assertIsDisplayed()
        composeRule.onNodeWithTag("editor.reset").performClick()
        composeRule.onNodeWithContentDescription("Page 1 image, rotated 0 degrees").assertIsDisplayed()

        // Editor controls are persistent content, not auto-hidden navigation chrome.
        Thread.sleep(3_100)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("editor.rotate").assertIsDisplayed()
        composeRule.onNodeWithTag("editor.reset").assertIsDisplayed()
    }
}
