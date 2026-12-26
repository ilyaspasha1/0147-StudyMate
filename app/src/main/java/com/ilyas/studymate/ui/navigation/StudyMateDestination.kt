package com.ilyas.studymate.ui.navigation

/**
 * Type-safe route definitions for StudyMate's Navigation Compose graph.
 */
sealed class StudyMateDestination(val route: String) {
    data object Splash : StudyMateDestination("splash")
    data object Home : StudyMateDestination("home")
    data object ArchitectureStatus : StudyMateDestination("architecture_status")

    companion object {
        val allDestinations: List<StudyMateDestination> = listOf(
            Splash,
            Home,
            ArchitectureStatus
        )
    }
}
