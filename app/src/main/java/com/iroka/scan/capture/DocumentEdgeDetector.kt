package com.iroka.scan.capture

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

data class Detection(val quad: DocumentQuad?, val stable: Boolean, val confidence: Float)

/**
 * Preview-time page proposal based on luminance segmentation and connected components.
 *
 * Unlike independent row/column peaks, a candidate must be one connected foreground region,
 * produce a convex four-corner hull, occupy a plausible portion of the frame, and have supported
 * boundaries. This intentionally rejects uncertain frames rather than guessing a page.
 */
class DocumentEdgeDetector(private val stabilityFrames: Int = 5) {
    private data class Candidate(
        val points: Array<Point>,
        val componentId: Int,
        val area: Int,
        val polygonArea: Float,
        val edgeSupport: Float,
        val score: Float,
    )
    private data class Point(val x: Float, val y: Float)

    private var previous: DocumentQuad? = null
    private var stableCount = 0

    fun detect(y: ByteArray, width: Int, height: Int, rotationDegrees: Int = 0): Detection {
        require(width > 8 && height > 8 && y.size >= width * height)
        val scale = max(1, max(width, height) / 320)
        val sw = (width + scale - 1) / scale
        val sh = (height + scale - 1) / scale
        val pixels = ByteArray(sw * sh)
        val histogram = IntArray(256)
        var p = 0
        for (row in 0 until sh) for (col in 0 until sw) {
            val value = y[min(row * scale, height - 1) * width + min(col * scale, width - 1)].toInt() and 255
            pixels[p++] = value.toByte()
            histogram[value]++
        }
        val threshold = otsuThreshold(histogram, pixels.size)
        val darkMean = classMean(histogram, 0, threshold)
        val lightMean = classMean(histogram, threshold + 1, 255)
        if (lightMean - darkMean < 16f) return miss()

        val labels = IntArray(pixels.size)
        var nextId = 0
        var best: Candidate? = null
        val queue = IntArray(pixels.size)
        for (brightForeground in listOf(true, false)) {
            val mask = BooleanArray(pixels.size) { i ->
                val v = pixels[i].toInt() and 255
                if (brightForeground) v > threshold else v <= threshold
            }
            for (start in pixels.indices) {
                if (!mask[start] || labels[start] != 0) continue
                nextId++
                var head = 0
                var tail = 0
                queue[tail++] = start
                labels[start] = nextId
                var minX = sw; var minY = sh; var maxX = 0; var maxY = 0
                var minSum = Int.MAX_VALUE; var maxSum = Int.MIN_VALUE
                var minDiff = Int.MAX_VALUE; var maxDiff = Int.MIN_VALUE
                var tl = start; var tr = start; var br = start; var bl = start
                var sumX = 0L; var sumY = 0L
                while (head < tail) {
                    val index = queue[head++]
                    val x = index % sw; val yy = index / sw
                    minX = min(minX, x); maxX = max(maxX, x)
                    minY = min(minY, yy); maxY = max(maxY, yy)
                    sumX += x; sumY += yy
                    val sum = x + yy; val diff = x - yy
                    if (sum < minSum) { minSum = sum; tl = index }
                    if (diff > maxDiff) { maxDiff = diff; tr = index }
                    if (sum > maxSum) { maxSum = sum; br = index }
                    if (diff < minDiff) { minDiff = diff; bl = index }
                    for (dy in -1..1) for (dx in -1..1) {
                        if (dx == 0 && dy == 0) continue
                        val nx = x + dx; val ny = yy + dy
                        if (nx !in 0 until sw || ny !in 0 until sh) continue
                        val ni = ny * sw + nx
                        if (mask[ni] && labels[ni] == 0) {
                            labels[ni] = nextId
                            queue[tail++] = ni
                        }
                    }
                }
                val ratio = tail.toFloat() / pixels.size
                if (ratio !in 0.12f..0.92f) continue
                if (maxX - minX < sw * .28f || maxY - minY < sh * .28f) continue
                val points = arrayOf(
                    Point((tl % sw).toFloat(), (tl / sw).toFloat()),
                    Point((tr % sw).toFloat(), (tr / sw).toFloat()),
                    Point((br % sw).toFloat(), (br / sw).toFloat()),
                    Point((bl % sw).toFloat(), (bl / sw).toFloat()),
                )
                if (points.toSet().size != 4 || !isConvex(points)) continue
                val polyArea = polygonArea(points)
                val areaRatio = polyArea / pixels.size
                val fillRatio = tail / polyArea.coerceAtLeast(1f)
                if (areaRatio !in 0.10f..0.90f || fillRatio !in 0.30f..1.45f) continue
                val edgeSupport = boundarySupport(points, labels, nextId, sw, sh)
                if (edgeSupport < .52f) continue
                val score = (0.35f * min(ratio / .45f, 1f) +
                    0.35f * edgeSupport + 0.30f * min(fillRatio, 1f)).coerceIn(0f, 1f)
                val candidate = Candidate(points, nextId, tail, polyArea, edgeSupport, score)
                if (candidate.score > (best?.score ?: Float.NEGATIVE_INFINITY)) best = candidate
            }
        }
        val candidate = best ?: return miss()
        val q = candidate.points
        val frame = FrameGeometry(width, height, rotationDegrees)
        val quad = DocumentQuad(
            frame.normalize((q[0].x * scale).toInt(), (q[0].y * scale).toInt()),
            frame.normalize((q[1].x * scale).toInt(), (q[1].y * scale).toInt()),
            frame.normalize((q[2].x * scale).toInt(), (q[2].y * scale).toInt()),
            frame.normalize((q[3].x * scale).toInt(), (q[3].y * scale).toInt()),
            candidate.score,
        )
        val old = previous
        stableCount = if (old != null && old.corners().zip(quad.corners()).all { (a, b) ->
            abs(a.x - b.x) < .025f && abs(a.y - b.y) < .025f
        }) stableCount + 1 else 1
        previous = quad
        return Detection(quad, stableCount >= stabilityFrames, candidate.score)
    }

    fun reset() { previous = null; stableCount = 0 }

    private fun miss(): Detection {
        previous = null
        stableCount = 0
        return Detection(null, false, 0f)
    }

    private fun otsuThreshold(histogram: IntArray, total: Int): Int {
        var sum = 0L
        for (i in histogram.indices) sum += i.toLong() * histogram[i]
        var backgroundWeight = 0
        var backgroundSum = 0L
        var bestVariance = -1.0
        var threshold = 127
        for (i in 0..254) {
            backgroundWeight += histogram[i]
            if (backgroundWeight == 0) continue
            val foregroundWeight = total - backgroundWeight
            if (foregroundWeight == 0) break
            backgroundSum += i.toLong() * histogram[i]
            val meanBackground = backgroundSum.toDouble() / backgroundWeight
            val meanForeground = (sum - backgroundSum).toDouble() / foregroundWeight
            val delta = meanBackground - meanForeground
            val variance = backgroundWeight.toDouble() * foregroundWeight * delta * delta
            if (variance > bestVariance) { bestVariance = variance; threshold = i }
        }
        return threshold
    }

    private fun classMean(histogram: IntArray, from: Int, to: Int): Float {
        var count = 0L; var sum = 0L
        for (i in from.coerceAtLeast(0)..to.coerceAtMost(255)) {
            count += histogram[i]; sum += i.toLong() * histogram[i]
        }
        return if (count == 0L) 0f else sum.toFloat() / count
    }

    private fun polygonArea(points: Array<Point>): Float {
        var twice = 0f
        for (i in points.indices) {
            val a = points[i]; val b = points[(i + 1) % points.size]
            twice += a.x * b.y - b.x * a.y
        }
        return abs(twice) / 2f
    }

    private fun isConvex(points: Array<Point>): Boolean {
        var sign = 0
        for (i in points.indices) {
            val a = points[i]; val b = points[(i + 1) % 4]; val c = points[(i + 2) % 4]
            val cross = (b.x - a.x) * (c.y - b.y) - (b.y - a.y) * (c.x - b.x)
            if (abs(cross) < 2f) return false
            val current = if (cross > 0f) 1 else -1
            if (sign != 0 && sign != current) return false
            sign = current
        }
        return true
    }

    private fun boundarySupport(points: Array<Point>, labels: IntArray, id: Int, width: Int, height: Int): Float {
        val centerX = points.sumOf { it.x.toDouble() }.toFloat() / 4f
        val centerY = points.sumOf { it.y.toDouble() }.toFloat() / 4f
        var supported = 0; var samples = 0
        for (i in points.indices) {
            val a = points[i]; val b = points[(i + 1) % 4]
            val dx = b.x - a.x; val dy = b.y - a.y
            val length = kotlin.math.hypot(dx, dy)
            if (length < 8f) continue
            var nx = -dy / length; var ny = dx / length
            val midX = (a.x + b.x) / 2f; val midY = (a.y + b.y) / 2f
            if ((centerX - midX) * nx + (centerY - midY) * ny < 0f) { nx = -nx; ny = -ny }
            for (step in 1..9) {
                val t = step / 10f
                val x = a.x + dx * t; val y = a.y + dy * t
                val insideX = (x + nx * 2.5f).toInt().coerceIn(0, width - 1)
                val insideY = (y + ny * 2.5f).toInt().coerceIn(0, height - 1)
                val outsideX = (x - nx * 2.5f).toInt().coerceIn(0, width - 1)
                val outsideY = (y - ny * 2.5f).toInt().coerceIn(0, height - 1)
                samples++
                if (labels[insideY * width + insideX] == id && labels[outsideY * width + outsideX] != id) supported++
            }
        }
        return if (samples == 0) 0f else supported.toFloat() / samples
    }
}
