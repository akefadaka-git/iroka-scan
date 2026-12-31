package com.iroka.scan.capture

import java.util.UUID

data class CapturedPage(
    val id: String = UUID.randomUUID().toString(),
    val originalPath: String,
    val geometry: DocumentQuad?,
    val rotationDegrees: Int = 0,
)

class MultiPageSession(initialPages: List<CapturedPage> = emptyList()) {
    init { mutablePages.addAll(initialPages) }
    private val mutablePages = mutableListOf<CapturedPage>()
    val pages: List<CapturedPage> get() = mutablePages.toList()
    fun add(page: CapturedPage) { mutablePages.add(page) }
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
