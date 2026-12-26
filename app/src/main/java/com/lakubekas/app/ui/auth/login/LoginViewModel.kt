package com.lakubekas.app.ui.auth.login

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.toRoute
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.core.util.Validators
import com.lakubekas.app.core.util.toUiText
import com.lakubekas.app.data.repository.AuthRepository
import com.lakubekas.app.di.container
import com.lakubekas.app.ui.navigation.LoginRoute
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LoginUiState(
    val email: String = "",
    val password: String = "",
    val emailError: UiText? = null,
    val passwordError: UiText? = null,
    val generalError: UiText? = null,
    val isLoading: Boolean = false,
    val justRegistered: Boolean = false,
)

sealed interface LoginEvent {
    data class LoggedIn(val isAdmin: Boolean) : LoginEvent
}

/** MVVM: state formulir login dan proses login (REQ-AUTH-05, 06). */
class LoginViewModel(
    private val authRepository: AuthRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<LoginRoute>()

    private val _uiState = MutableStateFlow(
        LoginUiState(
            email = route.registeredEmail.orEmpty(),
            justRegistered = route.registeredEmail != null,
        )
    )
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _events = Channel<LoginEvent>(Channel.BUFFERED)
    val events: Flow<LoginEvent> = _events.receiveAsFlow()

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, emailError = null, generalError = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, passwordError = null, generalError = null) }
    }

    fun submit() {
        val state = _uiState.value
        if (state.isLoading) return

        val emailError = Validators.email(state.email).toUiText()
        val passwordError = Validators.passwordRequired(state.password).toUiText()
        if (emailError != null || passwordError != null) {
            _uiState.update { it.copy(emailError = emailError, passwordError = passwordError) }
            return
        }

        _uiState.update { it.copy(isLoading = true, generalError = null, justRegistered = false) }
        viewModelScope.launch {
            when (val result = authRepository.login(state.email, state.password)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false, password = "") }
                    _events.send(LoginEvent.LoggedIn(result.data.isAdmin))
                }
                is ApiResult.Error -> _uiState.update {
                    it.copy(
                        isLoading = false,
                        emailError = result.fieldErrors["email"]?.let { UiText.Raw(it) },
                        passwordError = result.fieldErrors["password"]?.let { UiText.Raw(it) },
                        generalError = result.message,
                    )
                }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { LoginViewModel(container().authRepository, createSavedStateHandle()) }
        }
    }
}
