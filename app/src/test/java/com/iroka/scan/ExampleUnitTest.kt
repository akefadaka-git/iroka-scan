package com.iroka.scan

import org.junit.Assert.assertEquals
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun applicationIdentity_isStable() {
        assertEquals("com.iroka.scan", BuildConfig.APPLICATION_ID)
    }
}
