package com.iroka.scan.capture

import android.content.Context
import java.io.StringReader
import java.io.StringWriter
import java.util.Properties

data class DocumentSessionSnapshot(
    val pages: List<CapturedPage> = emptyList(),
    val pendingPage: CapturedPage? = null,
    val pendingRetakeTarget: String? = null,
)

interface SessionSnapshotStore {
    fun read(): String?
    fun write(value: String)
}

private class PreferencesSessionSnapshotStore(context: Context) : SessionSnapshotStore {
    private val preferences = context.getSharedPreferences("iroka_scan_document_session", Context.MODE_PRIVATE)

    override fun read(): String? = preferences.getString("snapshot", null)

    override fun write(value: String) {
        check(preferences.edit().putString("snapshot", value).commit()) {
            "Unable to persist document session"
        }
    }
}

/**
 * Persists the active document session after every user-visible mutation.
 * Source image files remain immutable; this snapshot stores only their paths
 * and page metadata. The pending capture is persisted before review is shown,
 * so process death cannot silently discard an unapproved capture.
 */
class DocumentSessionRepository(private val store: SessionSnapshotStore) {
    constructor(context: Context) : this(PreferencesSessionSnapshotStore(context.applicationContext))

    fun restore(): DocumentSessionSnapshot {
        val encoded = store.read() ?: return DocumentSessionSnapshot()
        return runCatching { decode(encoded) }.getOrElse { DocumentSessionSnapshot() }
    }

    fun save(
        pages: List<CapturedPage>,
        pendingPage: CapturedPage?,
        pendingRetakeTarget: String?,
    ) {
        store.write(encode(DocumentSessionSnapshot(pages.toList(), pendingPage, pendingRetakeTarget)))
    }

    private fun encode(snapshot: DocumentSessionSnapshot): String {
        val properties = Properties()
        properties.setProperty("schema", "3")
        properties.setProperty("page.count", snapshot.pages.size.toString())
        snapshot.pages.forEachIndexed { index, page -> writePage(properties, "page.$index", page) }
        properties.setProperty("pending.present", (snapshot.pendingPage != null).toString())
        snapshot.pendingPage?.let { writePage(properties, "pending", it) }
        snapshot.pendingRetakeTarget?.let { properties.setProperty("pending.retakeTarget", it) }
        return StringWriter().also { properties.store(it, "IROKA SCAN active document session") }.toString()
    }

    private fun decode(encoded: String): DocumentSessionSnapshot {
        val properties = Properties().apply { load(StringReader(encoded)) }
        val schema = properties.getProperty("schema")?.toIntOrNull()
        require(schema != null && schema in 1..3) { "Unsupported document session schema" }
        val count = properties.getProperty("page.count")?.toIntOrNull() ?: 0
        require(count in 0..10_000) { "Invalid page count" }
        val pages = (0 until count).map { readPage(properties, "page.$it") }
        val pending = if (properties.getProperty("pending.present") == "true") readPage(properties, "pending") else null
        return DocumentSessionSnapshot(pages, pending, properties.getProperty("pending.retakeTarget"))
    }

    private fun writePage(properties: Properties, prefix: String, page: CapturedPage) {
        properties.setProperty("$prefix.id", page.id)
        properties.setProperty("$prefix.path", page.originalPath)
        properties.setProperty("$prefix.rotation", page.rotationDegrees.toString())
        properties.setProperty("$prefix.brightness", page.brightness.toString())
        properties.setProperty("$prefix.contrast", page.contrast.toString())
        properties.setProperty("$prefix.colorMode", page.colorMode)
        properties.setProperty("$prefix.crop.left", page.cropRect.left.toString())
        properties.setProperty("$prefix.crop.top", page.cropRect.top.toString())
        properties.setProperty("$prefix.crop.right", page.cropRect.right.toString())
        properties.setProperty("$prefix.crop.bottom", page.cropRect.bottom.toString())
        properties.setProperty("$prefix.paperSize", page.paperSize)
        properties.setProperty("$prefix.outputScalePercent", page.outputScalePercent.toString())
        val quad = page.geometry
        properties.setProperty("$prefix.geometry.present", (quad != null).toString())
        if (quad != null) {
            val points = listOf(quad.topLeft, quad.topRight, quad.bottomRight, quad.bottomLeft)
            points.forEachIndexed { index, point ->
                properties.setProperty("$prefix.geometry.$index.x", point.x.toString())
                properties.setProperty("$prefix.geometry.$index.y", point.y.toString())
            }
            properties.setProperty("$prefix.geometry.confidence", quad.confidence.toString())
        }
    }

    private fun readPage(properties: Properties, prefix: String): CapturedPage {
        val id = requireNotNull(properties.getProperty("$prefix.id"))
        val path = requireNotNull(properties.getProperty("$prefix.path"))
        val rotation = properties.getProperty("$prefix.rotation")?.toIntOrNull() ?: 0
        val brightness = properties.getProperty("$prefix.brightness")?.toFloatOrNull() ?: 0f
        val contrast = properties.getProperty("$prefix.contrast")?.toFloatOrNull() ?: 1f
        val colorMode = properties.getProperty("$prefix.colorMode") ?: "original"
        val cropRect = CropRect(
            left = properties.getProperty("$prefix.crop.left")?.toFloatOrNull() ?: 0f,
            top = properties.getProperty("$prefix.crop.top")?.toFloatOrNull() ?: 0f,
            right = properties.getProperty("$prefix.crop.right")?.toFloatOrNull() ?: 1f,
            bottom = properties.getProperty("$prefix.crop.bottom")?.toFloatOrNull() ?: 1f,
        )
        val paperSize = properties.getProperty("$prefix.paperSize") ?: "original"
        val outputScalePercent = properties.getProperty("$prefix.outputScalePercent")?.toIntOrNull() ?: 100
        require(rotation in setOf(0, 90, 180, 270)) { "Invalid page rotation" }
        require(brightness in -100f..100f && contrast in 0.5f..2f) { "Invalid image adjustment" }
        require(colorMode in setOf("original", "grayscale", "black_white")) { "Invalid color mode" }
        require(paperSize in MultiPageSession.PAPER_SIZES) { "Invalid paper size" }
        require(outputScalePercent in 25..100 && outputScalePercent % 25 == 0) { "Invalid output scale" }
        val geometry = if (properties.getProperty("$prefix.geometry.present") == "true") {
            fun point(index: Int) = NormalizedPoint(
                requireNotNull(properties.getProperty("$prefix.geometry.$index.x")).toFloat(),
                requireNotNull(properties.getProperty("$prefix.geometry.$index.y")).toFloat(),
            )
            DocumentQuad(point(0), point(1), point(2), point(3),
                requireNotNull(properties.getProperty("$prefix.geometry.confidence")).toFloat())
        } else null
        return CapturedPage(
            id = id,
            originalPath = path,
            geometry = geometry,
            rotationDegrees = rotation,
            brightness = brightness,
            contrast = contrast,
            colorMode = colorMode,
            cropRect = cropRect,
            paperSize = paperSize,
            outputScalePercent = outputScalePercent,
        )
    }
}
