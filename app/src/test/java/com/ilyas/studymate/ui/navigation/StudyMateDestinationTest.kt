package com.ilyas.studymate.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyMateDestinationTest {
    @Test
    fun definesUniqueNonBlankRoutes() {
        val routes = StudyMateDestination.allDestinations.map { it.route }
        assertEquals(3, routes.size)
        assertTrue(routes.all { it.isNotBlank() })
        assertEquals(routes.size, routes.toSet().size)
        assertEquals("splash", StudyMateDestination.Splash.route)
        assertEquals("home", StudyMateDestination.Home.route)
        assertEquals("architecture_status", StudyMateDestination.ArchitectureStatus.route)
    }
}
