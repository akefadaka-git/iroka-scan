package com.iroka.scan.capture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DocumentSessionRepositoryTest {
    private class MemoryStore : SessionSnapshotStore {
        var value: String? = null
        override fun read(): String? = value
        override fun write(value: String) { this.value = value }
    }

    @Test fun restoresApprovedPagesAndRotationAfterRepositoryRecreation() {
        val store = MemoryStore()
        val repository = DocumentSessionRepository(store)
        val page = CapturedPage(
            originalPath = "/private/captures/page-1.jpg",
            geometry = DocumentQuad(
                NormalizedPoint(0.1f, 0.1f),
                NormalizedPoint(0.9f, 0.1f),
                NormalizedPoint(0.9f, 0.9f),
                NormalizedPoint(0.1f, 0.9f),
                0.94f,
            ),
            rotationDegrees = 90,
        )
        repository.save(listOf(page), null, null)

        val restored = DocumentSessionRepository(store).restore()
        assertEquals(listOf(page), restored.pages)
        assertNull(restored.pendingPage)
        assertNull(restored.pendingRetakeTarget)
    }

    @Test fun restoresPendingCaptureAndRetakeTargetAfterProcessRestart() {
        val store = MemoryStore()
        val approved = CapturedPage(originalPath = "/private/captures/approved.jpg", geometry = null)
        val pending = CapturedPage(originalPath = "/private/captures/pending.jpg", geometry = null)
        DocumentSessionRepository(store).save(listOf(approved), pending, approved.id)

        val restored = DocumentSessionRepository(store).restore()
        assertEquals(listOf(approved), restored.pages)
        assertEquals(pending, restored.pendingPage)
        assertEquals(approved.id, restored.pendingRetakeTarget)
    }

    @Test fun persistsBrightnessContrastAndColorModeAcrossRepositoryRecreation() {
        val store = MemoryStore()
        val page = CapturedPage(originalPath = "/private/captures/original.jpg", geometry = null, rotationDegrees = 90, brightness = 24f, contrast = 1.4f, colorMode = "grayscale")
        DocumentSessionRepository(store).save(listOf(page), null, null)
        assertEquals(page, DocumentSessionRepository(store).restore().pages.single())
    }

    @Test fun persistsCropPaperAndOutputScaleAcrossRepositoryRecreation() {
        val store = MemoryStore()
        val page = CapturedPage(
            originalPath = "/private/captures/crop-source.jpg",
            geometry = null,
            cropRect = CropRect(0.08f, 0.12f, 0.92f, 0.88f),
            paperSize = "A4",
            outputScalePercent = 50,
        )
        DocumentSessionRepository(store).save(listOf(page), null, null)
        assertEquals(page, DocumentSessionRepository(store).restore().pages.single())
    }

    @Test fun truncatedPageRecordDoesNotPartiallyRestoreSession() {
        val store = MemoryStore().apply {
            value = "schema=1\npage.count=1\npage.0.id=only-an-id"
        }
        assertEquals(DocumentSessionSnapshot(), DocumentSessionRepository(store).restore())
    }

    @Test fun savingCompletedSessionClearsPreviouslyPendingCapture() {
        val store = MemoryStore()
        val pending = CapturedPage(originalPath = "/private/captures/pending.jpg", geometry = null)
        val repository = DocumentSessionRepository(store)
        repository.save(emptyList(), pending, null)
        val approved = CapturedPage(originalPath = "/private/captures/approved.jpg", geometry = null)
        repository.save(listOf(approved), null, null)
        val restored = DocumentSessionRepository(store).restore()
        assertEquals(listOf(approved), restored.pages)
        assertNull(restored.pendingPage)
        assertNull(restored.pendingRetakeTarget)
    }

    @Test fun corruptOrUnknownSnapshotsRestoreAsAnEmptySession() {
        val store = MemoryStore().apply { value = "schema=999\npage.count=1" }
        assertEquals(DocumentSessionSnapshot(), DocumentSessionRepository(store).restore())
    }
}
