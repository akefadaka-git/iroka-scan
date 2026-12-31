package com.iroka.scan.capture

import java.util.UUID

data class CapturedPage(
    val id: String = UUID.randomUUID().toString(),
    val originalPath: String,
    val geometry: DocumentQuad?,
    val rotationDegrees: Int = 0,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val colorMode: String = "original",
)

class MultiPageSession(initialPages: List<CapturedPage> = emptyList()) {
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
