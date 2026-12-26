package com.ilyas.studymate.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ilyas.studymate.data.local.StudyMateDatabaseContract
import com.ilyas.studymate.data.remote.ApiConfig
import com.ilyas.studymate.data.repository.ConnectivityChecker
import com.ilyas.studymate.data.repository.SystemHealthRepository
import com.ilyas.studymate.di.AppContainer
import com.ilyas.studymate.domain.model.AppResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FoundationUiState(
    val apiBaseUrl: String,
    val isOnline: Boolean,
    val databaseVersion: Int,
    val registeredTableCount: Int,
    val healthCheckMessage: String? = null,
    val isCheckingHealth: Boolean = false
)

class FoundationViewModel(
    apiConfig: ApiConfig,
    private val connectivityChecker: ConnectivityChecker,
    private val systemHealthRepository: SystemHealthRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        FoundationUiState(
            apiBaseUrl = apiConfig.normalizedBaseUrl,
            isOnline = connectivityChecker.isOnline(),
            databaseVersion = StudyMateDatabaseContract.DATABASE_VERSION,
            registeredTableCount = StudyMateDatabaseContract.ALL_TABLE_NAMES.size
        )
    )
    val uiState: StateFlow<FoundationUiState> = _uiState.asStateFlow()

    fun refreshStatus() {
        _uiState.update { it.copy(isOnline = connectivityChecker.isOnline()) }
    }

    fun checkApiHealth() {
        val online = connectivityChecker.isOnline()
        _uiState.update {
            it.copy(
                isOnline = online,
                isCheckingHealth = true,
                healthCheckMessage = null
            )
        }
        viewModelScope.launch {
            val result = systemHealthRepository.checkHealth()
            _uiState.update { current ->
                when (result) {
                    is AppResult.Success -> current.copy(
                        isCheckingHealth = false,
                        healthCheckMessage = "API ${result.data.status}: ${result.data.service}"
                    )
                    is AppResult.Error -> current.copy(
                        isCheckingHealth = false,
                        healthCheckMessage = result.message
                    )
                }
            }
        }
    }

    companion object {
        fun factory(appContainer: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(FoundationViewModel::class.java)) {
                        "Unknown ViewModel class: ${modelClass.name}"
                    }
                    return FoundationViewModel(
                        apiConfig = appContainer.apiConfig,
                        connectivityChecker = appContainer.connectivityChecker,
                        systemHealthRepository = appContainer.systemHealthRepository
                    ) as T
                }
            }
    }
}
