package com.iroka.scan.capture

import org.junit.Assert.*
import org.junit.Test

class AutoCaptureGateTest {
    private val page = DocumentQuad(
        NormalizedPoint(.1f, .1f), NormalizedPoint(.9f, .1f),
        NormalizedPoint(.9f, .9f), NormalizedPoint(.1f, .9f), .9f
    )

    @Test fun requiresStableDetectionAndEligibleQuality() {
        val gate = AutoCaptureGate()
        assertFalse(gate.shouldCapture(Detection(page, false, .9f), true, true))
        assertFalse(gate.shouldCapture(Detection(page, true, .9f), false, true))
        assertFalse(gate.shouldCapture(Detection(page, true, .9f), true, false))
        assertTrue(gate.shouldCapture(Detection(page, true, .9f), true, true))
    }

    @Test fun allowsCaptureWhenQualityIsEligibleDespiteAdvisoryWarnings() {
        val gate = AutoCaptureGate()
        assertTrue(gate.shouldCapture(Detection(page, true, .9f), true, true))
    }

    @Test fun capturesOnlyOnceUntilPageLeavesFrame() {
        val gate = AutoCaptureGate(missingFramesToRearm = 3)
        val stable = Detection(page, true, .9f)
        assertTrue(gate.shouldCapture(stable, true, true))
        assertFalse(gate.shouldCapture(stable, true, true))
        repeat(2) { assertFalse(gate.shouldCapture(Detection(null, false, 0f), false, true)) }
        assertFalse(gate.shouldCapture(stable, true, true))
        repeat(3) { assertFalse(gate.shouldCapture(Detection(null, false, 0f), false, true)) }
        assertTrue(gate.shouldCapture(stable, true, true))
    }

    @Test fun manualCaptureAlsoLatchesAndFailureRearms() {
        val gate = AutoCaptureGate()
        gate.markCaptured()
        assertFalse(gate.shouldCapture(Detection(page, true, .9f), true, true))
        gate.captureFailed()
        assertTrue(gate.shouldCapture(Detection(page, true, .9f), true, true))
    }

    @Test fun resetRearmsGate() {
        val gate = AutoCaptureGate()
        gate.markCaptured()
        gate.reset()
        assertTrue(gate.shouldCapture(Detection(page, true, .9f), true, true))
    }
}
