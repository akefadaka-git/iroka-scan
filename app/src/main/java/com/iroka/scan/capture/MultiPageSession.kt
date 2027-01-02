package com.iroka.scan.capture

import java.util.UUID

data class CropRect(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
) {
    init {
        require(left in 0f..0.95f && top in 0f..0.95f)
        require(right in 0.05f..1f && bottom in 0.05f..1f)
        require(right - left >= 0.05f && bottom - top >= 0.05f) {
            "Crop must retain at least five percent of the source width and height"
        }
    }
}

data class CapturedPage(
    val id: String = UUID.randomUUID().toString(),
    val originalPath: String,
    val geometry: DocumentQuad?,
    val rotationDegrees: Int = 0,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val colorMode: String = "original",
    val cropRect: CropRect = CropRect(),
    val paperSize: String = "original",
    val outputScalePercent: Int = 100,
)

class MultiPageSession(initialPages: List<CapturedPage> = emptyList()) {
    companion object {
        val PAPER_SIZES = setOf("original", "A3", "A4", "A5", "A6", "B5", "Letter", "Legal", "Tabloid")
    }
    private val mutablePages = initialPages.toMutableList()
    val pages: List<CapturedPage> get() = mutablePages.toList()
    fun add(page: CapturedPage) { mutablePages.add(page) }
    fun update(page: CapturedPage): Boolean {
        val index = mutablePages.indexOfFirst { it.id == page.id }
        if (index < 0) return false
        require(page.rotationDegrees in setOf(0, 90, 180, 270))
        require(page.brightness in -100f..100f)
        require(page.contrast in 0.5f..2f)
        require(page.colorMode in setOf("original", "grayscale", "black_white"))
        require(page.paperSize in PAPER_SIZES)
        require(page.outputScalePercent in 25..100 && page.outputScalePercent % 25 == 0)
        mutablePages[index] = page
        return true
    }
    fun delete(id: String): Boolean = mutablePages.removeAll { it.id == id }
    fun retake(id: String, replacement: CapturedPage): Boolean {
        val index = mutablePages.indexOfFirst { it.id == id }
        if (index < 0) return false
        mutablePages[index] = replacement.copy(id = id)
        return true
    }
    fun rotate(id: String, degrees: Int): Boolean {
        require(degrees % 90 == 0)
        val i = mutablePages.indexOfFirst { it.id == id }
        if (i < 0) return false
        mutablePages[i] = mutablePages[i].copy(rotationDegrees = (mutablePages[i].rotationDegrees + degrees).mod(360))
        return true
    }
    fun resetRotation(id: String): Boolean {
        val index = mutablePages.indexOfFirst { it.id == id }
        if (index < 0) return false
        mutablePages[index] = mutablePages[index].copy(rotationDegrees = 0)
        return true
    }
    fun move(from: Int, to: Int) {
        require(from in mutablePages.indices && to in mutablePages.indices)
        mutablePages.add(to, mutablePages.removeAt(from))
    }
}
