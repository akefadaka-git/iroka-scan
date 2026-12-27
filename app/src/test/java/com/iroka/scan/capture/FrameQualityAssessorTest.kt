package com.iroka.scan.capture

import org.junit.Assert.*
import org.junit.Test

class FrameQualityAssessorTest {
    @Test fun uniformDarkFrameIsFlaggedAsUnderexposedAndBlurred() {
        val result = FrameQualityAssessor.assess(ByteArray(100*100) { 20 },100,100,.2f)
        assertTrue(CaptureWarning.UNDEREXPOSED in result.warnings)
        assertTrue(CaptureWarning.BLUR in result.warnings)
        assertTrue(CaptureWarning.LOW_BOUNDARY_CONFIDENCE in result.warnings)
    }
    @Test fun brightSaturatedFrameIsFlaggedForGlare() {
        val result = FrameQualityAssessor.assess(ByteArray(100*100) { 255.toByte() },100,100,.9f)
        assertTrue(CaptureWarning.GLARE in result.warnings)
        assertTrue(CaptureWarning.OVEREXPOSED in result.warnings)
    }
}
