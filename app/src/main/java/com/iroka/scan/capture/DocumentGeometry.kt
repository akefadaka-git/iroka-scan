package com.iroka.scan.capture

import kotlin.math.hypot

/** Coordinates are normalized to the rotated source image: x/y in [0,1]. */
data class NormalizedPoint(val x: Float, val y: Float) {
    init { require(x in 0f..1f && y in 0f..1f) }
}

data class DocumentQuad(
    val topLeft: NormalizedPoint,
    val topRight: NormalizedPoint,
    val bottomRight: NormalizedPoint,
    val bottomLeft: NormalizedPoint,
    val confidence: Float,
) {
    init {
        require(confidence in 0f..1f)
        require(area() > 0.0001f) { "Quadrilateral must have non-zero area" }
    }

    fun area(): Float {
        val p = listOf(topLeft, topRight, bottomRight, bottomLeft)
        return (p.indices.sumOf { i ->
            val a = p[i]; val b = p[(i + 1) % p.size]
            (a.x * b.y - b.x * a.y).toDouble()
        }.toFloat() / 2f).let { kotlin.math.abs(it) }
    }

    fun corners() = listOf(topLeft, topRight, bottomRight, bottomLeft)
}

data class FrameGeometry(val width: Int, val height: Int, val rotationDegrees: Int) {
    init { require(width > 0 && height > 0); require(rotationDegrees in setOf(0, 90, 180, 270)) }
    fun normalize(x: Int, y: Int): NormalizedPoint {
        val (rx, ry, rw, rh) = when (rotationDegrees) {
            90 -> intArrayOf(height - 1 - y, x, height, width)
            180 -> intArrayOf(width - 1 - x, height - 1 - y, width, height)
            270 -> intArrayOf(y, width - 1 - x, height, width)
            else -> intArrayOf(x, y, width, height)
        }
        return NormalizedPoint((rx.toFloat() / (rw - 1).coerceAtLeast(1)).coerceIn(0f,1f),
            (ry.toFloat() / (rh - 1).coerceAtLeast(1)).coerceIn(0f,1f))
    }
}

data class PreviewPoint(val x: Float, val y: Float)

/** Maps rotated source-image coordinates into PreviewView's FILL_CENTER viewport. */
object PreviewCoordinateMapper {
    fun map(
        point: NormalizedPoint,
        sourceWidth: Int,
        sourceHeight: Int,
        rotationDegrees: Int,
        viewWidth: Float,
        viewHeight: Float,
    ): PreviewPoint {
        require(sourceWidth > 0 && sourceHeight > 0 && viewWidth > 0f && viewHeight > 0f)
        require(rotationDegrees in setOf(0, 90, 180, 270))
        val rotatedWidth = if (rotationDegrees == 90 || rotationDegrees == 270) sourceHeight else sourceWidth
        val rotatedHeight = if (rotationDegrees == 90 || rotationDegrees == 270) sourceWidth else sourceHeight
        val scale = maxOf(viewWidth / rotatedWidth, viewHeight / rotatedHeight)
        val renderedWidth = rotatedWidth * scale
        val renderedHeight = rotatedHeight * scale
        val offsetX = (viewWidth - renderedWidth) / 2f
        val offsetY = (viewHeight - renderedHeight) / 2f
        return PreviewPoint(
            point.x * renderedWidth + offsetX,
            point.y * renderedHeight + offsetY,
        )
    }
}
