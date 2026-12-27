package com.ilyas.studymate.ui.navigation

import com.ilyas.studymate.domain.model.UserRole

/**
 * Type-safe route definitions for StudyMate's Navigation Compose graph.
 */
sealed class StudyMateDestination(val route: String) {
    data object Splash : StudyMateDestination("splash")
    data object Login : StudyMateDestination("login")
    data object Register : StudyMateDestination("register")
    data object StudentHome : StudyMateDestination("student_home")
    data object AdminHome : StudyMateDestination("admin_home")
    data object ArchitectureStatus : StudyMateDestination("architecture_status")

    companion object {
        val allDestinations: List<StudyMateDestination>
            get() = listOf(
                Splash,
                Login,
                Register,
                StudentHome,
                AdminHome,
                ArchitectureStatus
            )

        fun authenticatedDestinationFor(role: UserRole): StudyMateDestination = when (role) {
            UserRole.STUDENT -> StudentHome
            UserRole.ADMIN -> AdminHome
        }
    }
}
