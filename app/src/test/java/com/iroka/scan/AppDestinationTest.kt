package com.iroka.scan

import com.iroka.scan.ui.navigation.AppDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AppDestinationTest {
    @Test
    fun primaryNavigationContainsAllSixDestinations() {
        assertEquals(
            listOf("HOME", "SCAN", "DOCUMENTS", "TOOLS", "VAULT", "SETTINGS"),
            AppDestination.entries.map { it.name },
        )
    }

    @Test
    fun destinationLabelsAreUniqueAndReadable() {
        val labels = AppDestination.entries.map { it.label }
        assertEquals(labels.size, labels.toSet().size)
        assertTrue(labels.all { it.isNotBlank() })
    }

    @Test
    fun everyDestinationHasAnIconAndDescription() {
        AppDestination.entries.forEach { destination ->
            assertNotNull(destination.icon)
            assertTrue(destination.description.isNotBlank())
        }
    }

    @Test
    fun everyDestinationSupportsAllSelectableIconPacks() {
        AppDestination.entries.forEach { destination ->
            assertNotNull(destination.iconFor("outlined"))
            assertNotNull(destination.iconFor("filled"))
            assertNotNull(destination.iconFor("rounded"))
        }
    }
}
