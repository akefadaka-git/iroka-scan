package com.iroka.scan.capture

import android.graphics.Bitmap
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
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
    fun cropPaperResizeAndAdvancedResetControlsAreFunctional() {
        val file = File.createTempFile("iroka-editor-source-", ".png")
        sourceFile = file
        val source = Bitmap.createBitmap(120, 160, Bitmap.Config.ARGB_8888)
        FileOutputStream(file).use { source.compress(Bitmap.CompressFormat.PNG, 100, it) }
        source.recycle()

        composeRule.setContent {
            var page by remember { mutableStateOf(CapturedPage(originalPath = file.absolutePath, geometry = null)) }
            MaterialTheme {
                PageEditorEntryScreen(page = page, pageNumber = 1, onBack = {}, onUpdate = { page = it })
            }
        }
        composeRule.onNodeWithTag("editor.tool.Crop").performClick()
        composeRule.onNodeWithTag("editor.crop.left").assertIsDisplayed()
        composeRule.onNodeWithTag("editor.crop.right").assertIsDisplayed()
        composeRule.onNodeWithTag("editor.tool.Paper").performClick()
        composeRule.onNodeWithTag("editor.paper.A4").assertIsDisplayed()
        composeRule.onNodeWithTag("editor.paper.A4").performClick()
        composeRule.onNodeWithTag("editor.tool.Resize").performClick()
        composeRule.onNodeWithTag("editor.scale.50").performClick()
        composeRule.onNodeWithTag("editor.tool.Advanced").performClick()
        composeRule.onNodeWithTag("editor.reset-all").performClick()
        composeRule.onNodeWithTag("editor.tool.Paper").performClick()
        composeRule.onNodeWithTag("editor.paper.original").assertIsDisplayed()
        composeRule.onNodeWithTag("editor.tool.Resize").performClick()
        composeRule.onNodeWithTag("editor.scale.100").assertIsDisplayed()
    }

    @Test
    fun editorControlsStayVisibleAndRotateThenResetRenderedImage() {
        val file = File.createTempFile("iroka-editor-source-", ".png")
        sourceFile = file
        val source = Bitmap.createBitmap(64, 96, Bitmap.Config.ARGB_8888)
        FileOutputStream(file).use { source.compress(Bitmap.CompressFormat.PNG, 100, it) }
        source.recycle()

        composeRule.setContent {
            var page by remember { mutableStateOf(CapturedPage(originalPath = file.absolutePath, geometry = null)) }
            MaterialTheme {
                PageEditorEntryScreen(
                    page = page,
                    pageNumber = 1,
                    onBack = {},
                    onUpdate = { updated -> page = updated },
                )
            }
        }
        composeRule.onNodeWithTag("editor.tool.Adjust").assertIsDisplayed()
        composeRule.onNodeWithTag("editor.brightness").assertIsDisplayed()
        composeRule.onNodeWithTag("editor.contrast").assertIsDisplayed()
        composeRule.onNodeWithTag("editor.tool.Color").performClick()
        composeRule.onNodeWithTag("editor.mode.grayscale").assertIsDisplayed()
        composeRule.onNodeWithTag("editor.mode.grayscale").performClick()
        composeRule.onNodeWithContentDescription("Page 1 image, rotated 0 degrees, grayscale mode").assertIsDisplayed()
        composeRule.onNodeWithTag("editor.tool.Rotate").performClick()
        composeRule.onNodeWithTag("editor.rotate").assertIsDisplayed()
        composeRule.onNodeWithTag("editor.reset").assertIsDisplayed()
        composeRule.waitUntil(10_000) {
            composeRule.onAllNodesWithTag("editor.page-image").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("editor.rotate").performClick()
        composeRule.onNodeWithContentDescription("Page 1 image, rotated 90 degrees, grayscale mode").assertIsDisplayed()
        composeRule.onNodeWithTag("editor.reset").performClick()
        composeRule.onNodeWithContentDescription("Page 1 image, rotated 0 degrees, original mode").assertIsDisplayed()

        // Editor controls are persistent content, not auto-hidden navigation chrome.
        Thread.sleep(3_100)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("editor.tool.Rotate").assertIsDisplayed()
        composeRule.onNodeWithTag("editor.rotate").assertIsDisplayed()
        composeRule.onNodeWithTag("editor.reset").assertIsDisplayed()
    }
}
