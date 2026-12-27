package com.ilyas.studymate.ui.navigation

import com.ilyas.studymate.domain.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyMateDestinationTest {
    @Test
    fun definesUniqueNonBlankRoutes() {
        val routes = StudyMateDestination.allDestinations.map { it.route }
        assertEquals(6, routes.size)
        assertTrue(routes.all { it.isNotBlank() })
        assertEquals(routes.size, routes.toSet().size)
        assertEquals("splash", StudyMateDestination.Splash.route)
        assertEquals("login", StudyMateDestination.Login.route)
        assertEquals("register", StudyMateDestination.Register.route)
        assertEquals("student_home", StudyMateDestination.StudentHome.route)
        assertEquals("admin_home", StudyMateDestination.AdminHome.route)
        assertEquals("architecture_status", StudyMateDestination.ArchitectureStatus.route)
    }

    @Test
    fun mapsRolesToDedicatedAuthenticatedDestinations() {
        assertEquals(
            StudyMateDestination.StudentHome,
            StudyMateDestination.authenticatedDestinationFor(UserRole.STUDENT)
        )
        assertEquals(
            StudyMateDestination.AdminHome,
            StudyMateDestination.authenticatedDestinationFor(UserRole.ADMIN)
        )
    }
}
