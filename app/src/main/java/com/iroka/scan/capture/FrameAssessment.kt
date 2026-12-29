package com.iroka.scan.capture

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class CaptureWarning { BLUR, GLARE, UNDEREXPOSED, OVEREXPOSED, LOW_BOUNDARY_CONFIDENCE }

data class FrameAssessment(
    val sharpness: Float,
    val glareRatio: Float,
    val meanExposure: Float,
    val boundaryConfidence: Float,
    val warnings: Set<CaptureWarning>,
) {
    val isAcceptable: Boolean get() = warnings.isEmpty()
    /**
     * Advisory warnings (mild blur, glare or exposure) do not automatically disable auto capture.
     * Severe image defects and unreliable boundaries still block automatic capture.
     */
    val isAutoCaptureEligible: Boolean
        get() = sharpness >= 0.022f &&
            glareRatio <= 0.12f &&
            meanExposure in 0.10f..0.96f &&
            boundaryConfidence >= 0.48f
}

/** Lightweight luminance metrics. Values are normalized to 0..1; input is a Y plane. */
object FrameQualityAssessor {
    fun assess(y: ByteArray, width: Int, height: Int, boundaryConfidence: Float): FrameAssessment {
        require(width >= 3 && height >= 3 && y.size >= width * height)
        val sampleStep = max(1, min(width, height) / 160)
        var sum = 0L; var glare = 0; var count = 0
        var lapSum = 0L; var lapCount = 0
        for (row in 1 until height - 1 step sampleStep) for (col in 1 until width - 1 step sampleStep) {
            val i = row * width + col
            val v = y[i].toInt() and 255
            sum += v; count++
            if (v >= 248) glare++
            val lap = 4 * v - (y[i-1].toInt() and 255) - (y[i+1].toInt() and 255) -
                (y[i-width].toInt() and 255) - (y[i+width].toInt() and 255)
            lapSum += abs(lap.toLong()); lapCount++
        }
        val exposure = sum.toFloat() / (count * 255f)
        val glareRatio = glare.toFloat() / count
        val sharpness = (lapSum.toFloat() / lapCount / 255f).coerceIn(0f,1f)
        val warnings = buildSet {
            if (sharpness < 0.035f) add(CaptureWarning.BLUR)
            if (glareRatio > 0.035f) add(CaptureWarning.GLARE)
            if (exposure < 0.18f) add(CaptureWarning.UNDEREXPOSED)
            if (exposure > 0.88f) add(CaptureWarning.OVEREXPOSED)
            if (boundaryConfidence < 0.48f) add(CaptureWarning.LOW_BOUNDARY_CONFIDENCE)
        }
        return FrameAssessment(sharpness, glareRatio, exposure, boundaryConfidence.coerceIn(0f,1f), warnings)
    }
}
