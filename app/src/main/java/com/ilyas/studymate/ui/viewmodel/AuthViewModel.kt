package com.ilyas.studymate.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ilyas.studymate.domain.model.AppResult
import com.ilyas.studymate.domain.repository.AuthRepository
import com.ilyas.studymate.domain.repository.AuthSessionState
import com.ilyas.studymate.domain.validation.AuthValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val isRefreshingProfile: Boolean = false,
    val isLoggingOut: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val fieldErrors: Map<String, String> = emptyMap()
)

class AuthViewModel(
    private val authRepository: AuthRepository
) : ViewModel() {

    val sessionState: StateFlow<AuthSessionState> = authRepository.sessionState

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun restoreSession() {
        viewModelScope.launch {
            authRepository.restoreSession()
        }
    }

    fun login(email: String, password: String) {
        val validationErrors = AuthValidator.validateLogin(email = email, password = password)
        if (validationErrors.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = null,
                    infoMessage = null,
                    fieldErrors = validationErrors
                )
            }
            return
        }

        authRepository.clearSessionMessage()
        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null,
                infoMessage = null,
                fieldErrors = emptyMap()
            )
        }
        viewModelScope.launch {
            when (val result = authRepository.login(email = email, password = password)) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = null,
                        infoMessage = null,
                        fieldErrors = emptyMap()
                    )
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = result.message,
                        fieldErrors = result.fieldErrors
                    )
                }
            }
        }
    }

    fun registerStudent(
        name: String,
        email: String,
        password: String,
        confirmPassword: String
    ) {
        val validationErrors = AuthValidator.validateRegistration(
            name = name,
            email = email,
            password = password,
            confirmPassword = confirmPassword
        )
        if (validationErrors.isNotEmpty()) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    errorMessage = null,
                    infoMessage = null,
                    fieldErrors = validationErrors
                )
            }
            return
        }

        authRepository.clearSessionMessage()
        _uiState.update {
            it.copy(
                isLoading = true,
                errorMessage = null,
                infoMessage = null,
                fieldErrors = emptyMap()
            )
        }
        viewModelScope.launch {
            when (
                val result = authRepository.registerStudent(
                    name = name,
                    email = email,
                    password = password
                )
            ) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = null,
                        infoMessage = "Account created successfully.",
                        fieldErrors = emptyMap()
                    )
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = result.message,
                        fieldErrors = result.fieldErrors
                    )
                }
            }
        }
    }

    fun refreshProfile() {
        _uiState.update {
            it.copy(
                isRefreshingProfile = true,
                errorMessage = null,
                infoMessage = null
            )
        }
        viewModelScope.launch {
            when (val result = authRepository.fetchProfile()) {
                is AppResult.Success -> _uiState.update {
                    it.copy(
                        isRefreshingProfile = false,
                        infoMessage = "Profile refreshed."
                    )
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(
                        isRefreshingProfile = false,
                        errorMessage = result.message
                    )
                }
            }
        }
    }

    fun logout(allDevices: Boolean = false) {
        _uiState.update {
            it.copy(
                isLoggingOut = true,
                errorMessage = null,
                infoMessage = null
            )
        }
        viewModelScope.launch {
            authRepository.logout(allDevices = allDevices)
            _uiState.value = AuthUiState()
        }
    }

    fun clearFeedback() {
        _uiState.update {
            it.copy(errorMessage = null, infoMessage = null, fieldErrors = emptyMap())
        }
    }

    fun clearFieldError(field: String) {
        _uiState.update { current ->
            if (!current.fieldErrors.containsKey(field)) {
                current
            } else {
                current.copy(fieldErrors = current.fieldErrors - field)
            }
        }
    }

    companion object {
        fun factory(authRepository: AuthRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(AuthViewModel::class.java)) {
                        "Unknown ViewModel class: ${modelClass.name}"
                    }
                    return AuthViewModel(authRepository = authRepository) as T
                }
            }
    }
}
