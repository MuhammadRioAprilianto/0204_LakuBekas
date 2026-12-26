package com.lakubekas.app.ui.auth.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.lakubekas.app.core.network.ApiResult
import com.lakubekas.app.core.util.UiText
import com.lakubekas.app.core.util.Validators
import com.lakubekas.app.core.util.toUiText
import com.lakubekas.app.data.repository.AuthRepository
import com.lakubekas.app.di.container
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegisterUiState(
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val password: String = "",
    val passwordConfirm: String = "",
    val nameError: UiText? = null,
    val emailError: UiText? = null,
    val phoneError: UiText? = null,
    val passwordError: UiText? = null,
    val passwordConfirmError: UiText? = null,
    val generalError: UiText? = null,
    val isLoading: Boolean = false,
)

sealed interface RegisterEvent {
    data class Registered(val email: String) : RegisterEvent
}

/** MVVM: formulir registrasi dengan validasi per field (REQ-AUTH-01..03). */
class RegisterViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(RegisterUiState())
    val uiState: StateFlow<RegisterUiState> = _uiState.asStateFlow()

    private val _events = Channel<RegisterEvent>(Channel.BUFFERED)
    val events: Flow<RegisterEvent> = _events.receiveAsFlow()

    fun onNameChange(value: String) = _uiState.update { it.copy(name = value, nameError = null, generalError = null) }
    fun onEmailChange(value: String) = _uiState.update { it.copy(email = value, emailError = null, generalError = null) }
    fun onPhoneChange(value: String) = _uiState.update { it.copy(phone = value, phoneError = null, generalError = null) }
    fun onPasswordChange(value: String) = _uiState.update { it.copy(password = value, passwordError = null, generalError = null) }
    fun onPasswordConfirmChange(value: String) =
        _uiState.update { it.copy(passwordConfirm = value, passwordConfirmError = null, generalError = null) }

    fun submit() {
        val s = _uiState.value
        if (s.isLoading) return

        val validated = s.copy(
            nameError = Validators.name(s.name).toUiText(),
            emailError = Validators.email(s.email).toUiText(),
            phoneError = Validators.phone(s.phone).toUiText(),
            passwordError = Validators.newPassword(s.password).toUiText(),
            passwordConfirmError = Validators.passwordConfirm(s.password, s.passwordConfirm).toUiText(),
        )
        val hasError = listOf(
            validated.nameError, validated.emailError, validated.phoneError,
            validated.passwordError, validated.passwordConfirmError,
        ).any { it != null }
        if (hasError) {
            _uiState.value = validated
            return
        }

        _uiState.update { it.copy(isLoading = true, generalError = null) }
        viewModelScope.launch {
            when (val result = authRepository.register(s.name, s.email, s.phone, s.password)) {
                is ApiResult.Success -> {
                    _uiState.update { it.copy(isLoading = false) }
                    _events.send(RegisterEvent.Registered(result.data.email))
                }
                is ApiResult.Error -> {
                    val field = result.fieldErrors
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            nameError = field["name"]?.let { msg -> UiText.Raw(msg) },
                            emailError = field["email"]?.let { msg -> UiText.Raw(msg) },
                            phoneError = field["phone"]?.let { msg -> UiText.Raw(msg) },
                            passwordError = field["password"]?.let { msg -> UiText.Raw(msg) },
                            generalError = if (field.isEmpty()) result.message else null,
                        )
                    }
                }
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { RegisterViewModel(container().authRepository) }
        }
    }
}
