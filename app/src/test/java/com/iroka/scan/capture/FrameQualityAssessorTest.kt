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
    @Test fun advisoryWarningsCanRemainAutoCaptureEligible() {
        val mildWarnings = FrameAssessment(
            sharpness = .025f,
            glareRatio = .06f,
            meanExposure = .13f,
            boundaryConfidence = .82f,
            warnings = setOf(CaptureWarning.BLUR, CaptureWarning.GLARE, CaptureWarning.UNDEREXPOSED),
        )
        assertFalse(mildWarnings.isAcceptable)
        assertTrue(mildWarnings.isAutoCaptureEligible)
    }

    @Test fun severeQualityDefectsBlockAutomaticCapture() {
        assertFalse(FrameAssessment(.01f, .01f, .45f, .9f, setOf(CaptureWarning.BLUR)).isAutoCaptureEligible)
        assertFalse(FrameAssessment(.2f, .14f, .75f, .9f, setOf(CaptureWarning.GLARE)).isAutoCaptureEligible)
        assertFalse(FrameAssessment(.2f, .01f, .06f, .9f, setOf(CaptureWarning.UNDEREXPOSED)).isAutoCaptureEligible)
    }

    @Test fun brightSaturatedFrameIsFlaggedForGlare() {
        val result = FrameQualityAssessor.assess(ByteArray(100*100) { 255.toByte() },100,100,.9f)
        assertTrue(CaptureWarning.GLARE in result.warnings)
        assertTrue(CaptureWarning.OVEREXPOSED in result.warnings)
    }
}
