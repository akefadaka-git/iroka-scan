package com.iroka.scan.capture

import org.junit.Assert.*
import org.junit.Test

class MultiPageSessionTest {
    @Test fun constructorRestoresOrderedPagesFromPersistedSnapshot() {
        val first = CapturedPage(originalPath = "first.jpg", geometry = null)
        val second = CapturedPage(originalPath = "second.jpg", geometry = null)
        val restored = MultiPageSession(listOf(first, second))
        assertEquals(listOf(first, second), restored.pages)
    }

    @Test fun resetRotationRestoresOriginalOrientationAndPreservesSource() {
        val session = MultiPageSession()
        val page = CapturedPage(originalPath = "immutable-original.jpg", geometry = null)
        session.add(page)
        assertTrue(session.rotate(page.id, 90))
        assertTrue(session.rotate(page.id, 90))
        assertEquals(180, session.pages.single().rotationDegrees)
        assertTrue(session.resetRotation(page.id))
        val restored = session.pages.single()
        assertEquals(0, restored.rotationDegrees)
        assertEquals("immutable-original.jpg", restored.originalPath)
        assertTrue(session.resetRotation(page.id))
        assertFalse(session.resetRotation("missing-page"))
    }

    @Test fun updatePersistsNonDestructiveEditRecipeWithoutChangingSourcePath() {
        val session = MultiPageSession()
        val page = CapturedPage(originalPath = "immutable.jpg", geometry = null)
        session.add(page)
        val edited = page.copy(brightness = 18f, contrast = 1.35f, colorMode = "grayscale", rotationDegrees = 90)
        assertTrue(session.update(edited))
        assertEquals(edited, session.pages.single())
        assertEquals("immutable.jpg", session.pages.single().originalPath)
    }

    @Test fun rejectsInvalidEditRecipeValues() {
        val session = MultiPageSession()
        val page = CapturedPage(originalPath = "immutable.jpg", geometry = null)
        session.add(page)
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { session.update(page.copy(contrast = 9f)) }
    }

    @Test fun cropPaperAndOutputScaleAreValidatedAndUpdatedNonDestructively() {
        val session = MultiPageSession()
        val page = CapturedPage(originalPath = "immutable.jpg", geometry = null)
        session.add(page)
        val edited = page.copy(cropRect = CropRect(0.05f, 0.1f, 0.95f, 0.9f), paperSize = "A4", outputScalePercent = 50)
        assertTrue(session.update(edited))
        assertEquals(edited, session.pages.single())
        assertEquals("immutable.jpg", session.pages.single().originalPath)
        assertThrows(IllegalArgumentException::class.java) { CropRect(0f, 0f, 0.04f, 1f) }
        assertThrows(IllegalArgumentException::class.java) { session.update(edited.copy(paperSize = "A7")) }
        assertThrows(IllegalArgumentException::class.java) { session.update(edited.copy(outputScalePercent = 40)) }
    }

    @Test fun supportsRetakeDeleteRotateAndReorder() {
        val session = MultiPageSession()
        val first = CapturedPage(originalPath="a.jpg",geometry=null)
        val second = CapturedPage(originalPath="b.jpg",geometry=null)
        session.add(first); session.add(second)
        assertTrue(session.rotate(first.id,90))
        assertEquals(90,session.pages.first().rotationDegrees)
        assertTrue(session.retake(first.id,CapturedPage(originalPath="replacement.jpg",geometry=null)))
        assertEquals(first.id,session.pages.first().id)
        assertEquals("replacement.jpg",session.pages.first().originalPath)
        session.move(0,1)
        assertEquals(second.id,session.pages.first().id)
        assertTrue(session.delete(first.id))
        assertEquals(1,session.pages.size)
    }
}
