package com.iroka.scan.capture

/**
 * One-shot automatic-capture gate. A captured page must leave the analysis frame for a short
 * run of frames before another automatic capture can occur.
 */
class AutoCaptureGate(private val missingFramesToRearm: Int = 8) {
    private var latched = false
    private var missingFrames = 0

    init { require(missingFramesToRearm > 0) }

    @Synchronized
    fun shouldCapture(detection: Detection, qualityAcceptable: Boolean, enabled: Boolean): Boolean {
        if (detection.quad == null) {
            missingFrames++
            if (missingFrames >= missingFramesToRearm) latched = false
            return false
        }
        missingFrames = 0
        if (!enabled || !detection.stable || !qualityAcceptable || latched) return false
        latched = true
        return true
    }

    @Synchronized
    fun markCaptured() {
        latched = true
        missingFrames = 0
    }

    @Synchronized
    fun captureFailed() {
        latched = false
    }

    @Synchronized
    fun reset() {
        latched = false
        missingFrames = 0
    }
}
