package com.iroka.scan.capture

import org.junit.Assert.*
import org.junit.Test

class MultiPageSessionTest {
    @Test fun supportsRetakeDeleteRotateAndReorder() {
        val session = MultiPageSession()
        val first = CapturedPage(originalPath="a.jpg",geometry=null)
        val second = CapturedPage(originalPath="b.jpg",geometry=null)
        session.add(first); session.add(second)
        assertTrue(session.rotate(first.id,90))
        assertEquals(90,session.pages.first().rotationDegrees)
        assertTrue(session.retake(first.id,CapturedPage(originalPath="replacement.jpg",geometry=null)))
        assertEquals(first.id,session.pages.first().id)
        assertEquals("replacement.jpg",session.pages.first().originalPath)
        session.move(0,1)
        assertEquals(second.id,session.pages.first().id)
        assertTrue(session.delete(first.id))
        assertEquals(1,session.pages.size)
    }
}
