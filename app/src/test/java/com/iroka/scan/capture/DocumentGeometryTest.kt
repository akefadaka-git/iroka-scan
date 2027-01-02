package com.iroka.scan.capture

import org.junit.Assert.*
import org.junit.Test

class DocumentGeometryTest {
    @Test fun normalizedPointsRejectOutOfBounds() {
        assertThrows(IllegalArgumentException::class.java) { NormalizedPoint(1.1f, .5f) }
    }
    @Test fun quadrilateralAreaIsNormalizedAndPositive() {
        val q = DocumentQuad(NormalizedPoint(.1f,.1f),NormalizedPoint(.9f,.1f),NormalizedPoint(.9f,.9f),NormalizedPoint(.1f,.9f),.9f)
        assertEquals(.64f, q.area(), .001f)
    }
    @Test fun rotatedFrameNormalizationStaysInUnitSquare() {
        val p = FrameGeometry(400,800,90).normalize(100,200)
        assertTrue(p.x in 0f..1f && p.y in 0f..1f)
    }
}
