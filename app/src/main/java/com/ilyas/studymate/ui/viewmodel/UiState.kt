package com.ilyas.studymate.ui.viewmodel

/**
 * Reusable screen state contract for StudyMate ViewModels.
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Empty(val message: String = "No items available yet.") : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
