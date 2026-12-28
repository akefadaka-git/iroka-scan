package com.iroka.scan.capture

import org.junit.Assert.*
import org.junit.Test
import kotlin.math.max

class DocumentEdgeDetectorTest {
    @Test fun stableHighContrastPageProducesNormalizedQuadrilateral() {
        val width = 160; val height = 220
        val frame = ByteArray(width * height) { 35 }
        for (y in 25 until 195) for (x in 20 until 140) frame[y * width + x] = 225.toByte()

        val detector = DocumentEdgeDetector(stabilityFrames = 3)
        val first = detector.detect(frame, width, height)
        assertNotNull(first.quad)
        assertTrue(first.confidence > .5f)
        assertFalse(first.stable)
        detector.detect(frame, width, height)
        val third = detector.detect(frame, width, height)
        assertTrue(third.stable)
        assertTrue(third.quad!!.corners().all { it.x in 0f..1f && it.y in 0f..1f })
        assertTrue(third.quad.area() > .30f)
    }

    @Test fun perspectivePageProducesConvexFourCornerProposal() {
        val width = 160; val height = 220
        val frame = ByteArray(width * height) { 28 }
        val polygon = listOf(
            30f to 20f, 135f to 35f, 125f to 190f, 15f to 175f
        )
        for (y in 0 until height) for (x in 0 until width) {
            if (insidePolygon(x + .5f, y + .5f, polygon)) frame[y * width + x] = 225.toByte()
        }
        val result = DocumentEdgeDetector().detect(frame, width, height)
        assertNotNull("A skewed page should produce a quadrilateral", result.quad)
        val quad = result.quad!!
        assertTrue(quad.area() > .30f)
        assertTrue(quad.corners().all { it.x in 0f..1f && it.y in 0f..1f })
    }

    @Test fun uniformBlankFrameDoesNotProducePage() {
        val frame = ByteArray(160 * 220) { 128.toByte() }
        val result = DocumentEdgeDetector().detect(frame, 160, 220)
        assertNull(result.quad)
        assertFalse(result.stable)
    }

    @Test fun lowContrastNoiseDoesNotProducePage() {
        val width = 160; val height = 220
        var seed = 73
        val frame = ByteArray(width * height) {
            seed = (seed * 1103515245 + 12345)
            (96 + ((seed ushr 16) and 15)).toByte()
        }
        val result = DocumentEdgeDetector().detect(frame, width, height)
        assertNull(result.quad)
    }

    @Test fun isolatedTextLikeComponentsDoNotBecomeDocument() {
        val width = 160; val height = 220
        val frame = ByteArray(width * height) { 30 }
        for (line in 0 until 9) {
            val top = 30 + line * 16
            for (y in top until top + 3) for (x in 28 until 132) frame[y * width + x] = 220.toByte()
        }
        val result = DocumentEdgeDetector().detect(frame, width, height)
        assertNull(result.quad)
    }

    @Test fun missingFrameResetsStability() {
        val width = 160; val height = 220
        val page = ByteArray(width * height) { 35 }
        for (y in 25 until 195) for (x in 20 until 140) page[y * width + x] = 225.toByte()
        val detector = DocumentEdgeDetector(stabilityFrames = 2)
        detector.detect(page, width, height)
        assertTrue(detector.detect(page, width, height).stable)
        detector.detect(ByteArray(width * height) { 128.toByte() }, width, height)
        assertFalse(detector.detect(page, width, height).stable)
    }

    private fun insidePolygon(x: Float, y: Float, points: List<Pair<Float, Float>>): Boolean {
        var inside = false
        var j = points.lastIndex
        for (i in points.indices) {
            val (xi, yi) = points[i]
            val (xj, yj) = points[j]
            if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) inside = !inside
            j = i
        }
        return inside
    }
}
