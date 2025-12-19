package com.dku.junseo.hithere.presentation.auth.register

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dku.junseo.hithere.domain.usecase.auth.RegisterUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RegisterViewModel @Inject constructor(
    private val registerUseCase: RegisterUseCase
) : ViewModel() {

    private val _viewState = MutableStateFlow(RegisterViewState())
    val viewState: StateFlow<RegisterViewState> = _viewState.asStateFlow()

    private val _events = MutableSharedFlow<RegisterEvent>()
    val events: SharedFlow<RegisterEvent> = _events.asSharedFlow()

    fun onEmailChanged(email: String) {
        _viewState.update {
            it.copy(
                email = email,
                isEmailValid = email.isEmpty() || email.endsWith("@dankook.ac.kr"),
                error = null
            )
        }
    }

    fun onPasswordChanged(password: String) {
        _viewState.update {
            it.copy(
                password = password,
                isPasswordValid = password.isEmpty() || password.length >= 6,
                isConfirmValid = it.confirmPassword.isEmpty() || it.confirmPassword == password,
                error = null
            )
        }
    }

    fun onConfirmPasswordChanged(confirmPassword: String) {
        _viewState.update {
            it.copy(
                confirmPassword = confirmPassword,
                isConfirmValid = confirmPassword.isEmpty() || confirmPassword == it.password,
                error = null
            )
        }
    }

    fun onRegisterClick() {
        val state = _viewState.value

        if (state.email.isBlank() || state.password.isBlank() || state.confirmPassword.isBlank()) {
            _viewState.update { it.copy(error = "모든 항목을 입력해주세요") }
            return
        }

        if (!state.email.endsWith("@dankook.ac.kr")) {
            _viewState.update {
                it.copy(
                    error = "단국대 이메일(@dankook.ac.kr)을 사용해주세요",
                    isEmailValid = false
                )
            }
            return
        }

        if (state.password.length < 6) {
            _viewState.update {
                it.copy(
                    error = "비밀번호는 최소 6자 이상이어야 합니다",
                    isPasswordValid = false
                )
            }
            return
        }

        if (state.password != state.confirmPassword) {
            _viewState.update {
                it.copy(
                    error = "비밀번호가 일치하지 않습니다",
                    isConfirmValid = false
                )
            }
            return
        }

        viewModelScope.launch {
            _viewState.update { it.copy(isLoading = true, error = null) }

            registerUseCase(
                email = state.email,
                password = state.password
            ).onSuccess { user ->
                _viewState.update { it.copy(isLoading = false, user = user) }
                _events.emit(RegisterEvent.NavigateToHome)
            }.onFailure { error ->
                val message = error.message ?: "회원가입에 실패했습니다"
                _viewState.update { it.copy(isLoading = false, error = message) }
                _events.emit(RegisterEvent.ShowError(message))
            }
        }
    }

    fun onLoginClick() {
        viewModelScope.launch {
            _events.emit(RegisterEvent.NavigateToLogin)
        }
    }
}
