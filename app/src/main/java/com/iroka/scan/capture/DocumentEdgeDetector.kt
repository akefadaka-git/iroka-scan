package com.iroka.scan.capture

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class Detection(val quad: DocumentQuad?, val stable: Boolean, val confidence: Float)

/**
 * Fast preview detector: Sobel edge energy with row/column projections.
 * This conservative rectangle proposal is deliberately confidence-gated; it never auto-captures
 * uncertain perspective geometry. A future contour/perspective solver can implement this contract.
 */
class DocumentEdgeDetector(private val stabilityFrames: Int = 5) {
    private var previous: DocumentQuad? = null
    private var stableCount = 0

    fun detect(y: ByteArray, width: Int, height: Int): Detection {
        require(width > 8 && height > 8 && y.size >= width * height)
        val stride = max(1, min(width, height) / 320)
        val rowEnergy = FloatArray(height)
        val colEnergy = FloatArray(width)
        var total = 0f
        for (r in 1 until height - 1 step stride) for (c in 1 until width - 1 step stride) {
            val i = r * width + c
            val gx = (y[i+1].toInt() and 255) - (y[i-1].toInt() and 255)
            val gy = (y[i+width].toInt() and 255) - (y[i-width].toInt() and 255)
            val e = (abs(gx) + abs(gy)).toFloat()
            rowEnergy[r] += e; colEnergy[c] += e; total += e
        }
        if (total <= 0f) return Detection(null, false, 0f)
        val marginX = width * 0.04f; val marginY = height * 0.04f
        val left = strongest(colEnergy, marginX.toInt(), (width * .42f).toInt())
        val right = strongest(colEnergy, (width * .58f).toInt(), width - marginX.toInt())
        val top = strongest(rowEnergy, marginY.toInt(), (height * .42f).toInt())
        val bottom = strongest(rowEnergy, (height * .58f).toInt(), height - marginY.toInt())
        if (right <= left || bottom <= top) return Detection(null, false, 0f)
        val coverage = ((right-left).toFloat()/width) * ((bottom-top).toFloat()/height)
        val confidence = ((coverage - .12f) / .55f).coerceIn(0f,1f) *
            ((rowEnergy[top] + rowEnergy[bottom] + colEnergy[left] + colEnergy[right]) / (total / 12f)).coerceIn(0f,1f)
        if (coverage < .12f || confidence < .25f) return Detection(null, false, confidence)
        val q = DocumentQuad(
            NormalizedPoint(left.toFloat()/width, top.toFloat()/height),
            NormalizedPoint(right.toFloat()/width, top.toFloat()/height),
            NormalizedPoint(right.toFloat()/width, bottom.toFloat()/height),
            NormalizedPoint(left.toFloat()/width, bottom.toFloat()/height), confidence)
        val old = previous
        stableCount = if (old != null && old.corners().zip(q.corners()).all { (a,b) ->
            abs(a.x-b.x) < .018f && abs(a.y-b.y) < .018f
        }) stableCount + 1 else 1
        previous = q
        return Detection(q, stableCount >= stabilityFrames, confidence)
    }

    fun reset() { previous = null; stableCount = 0 }

    private fun strongest(values: FloatArray, start: Int, end: Int): Int {
        var best = start.coerceIn(0, values.lastIndex); var score = -1f
        for (i in start.coerceIn(0, values.lastIndex)..end.coerceIn(0, values.lastIndex)) {
            if (values[i] > score) { score = values[i]; best = i }
        }
        return best
    }
}
