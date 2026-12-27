package com.iroka.scan.capture

import org.junit.Assert.*
import org.junit.Test

class DocumentEdgeDetectorTest {
    @Test fun stableHighContrastPageProducesNormalizedQuadrilateral() {
        val width = 160; val height = 220
        val frame = ByteArray(width * height) { 35 }
        for (y in 25 until 195) for (x in 20 until 140) frame[y * width + x] = 225.toByte()
        val detector = DocumentEdgeDetector(stabilityFrames = 3)
        val first = detector.detect(frame,width,height)
        assertNotNull(first.quad)
        assertTrue(first.confidence > 0f)
        val second = detector.detect(frame,width,height)
        val third = detector.detect(frame,width,height)
        assertTrue(third.stable)
        assertTrue(third.quad!!.corners().all { it.x in 0f..1f && it.y in 0f..1f })
    }
}
