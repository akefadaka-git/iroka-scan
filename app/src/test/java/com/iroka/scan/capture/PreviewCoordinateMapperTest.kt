package com.iroka.scan.capture

import org.junit.Assert.assertEquals
import org.junit.Test

class PreviewCoordinateMapperTest {
    @Test fun fillCenterCropsTopAndBottomForWideSource() {
        val mapped = PreviewCoordinateMapper.map(
            NormalizedPoint(.5f, .5f), sourceWidth = 1600, sourceHeight = 900,
            rotationDegrees = 0, viewWidth = 400f, viewHeight = 400f
        )
        assertEquals(200f, mapped.x, .01f)
        assertEquals(200f, mapped.y, .01f)
    }

    @Test fun rotatedFrameUsesSwappedDimensions() {
        val topLeft = PreviewCoordinateMapper.map(
            NormalizedPoint(0f, 0f), sourceWidth = 1600, sourceHeight = 900,
            rotationDegrees = 90, viewWidth = 400f, viewHeight = 800f
        )
        assertEquals(-25f, topLeft.x, .01f)
        assertEquals(0f, topLeft.y, .01f)
    }

    @Test fun centerCropOffsetsAreApplied() {
        val left = PreviewCoordinateMapper.map(
            NormalizedPoint(0f, .5f), sourceWidth = 1600, sourceHeight = 900,
            rotationDegrees = 0, viewWidth = 400f, viewHeight = 400f
        )
        assertEquals(-155.555f, left.x, .1f)
        assertEquals(200f, left.y, .01f)
    }
}
