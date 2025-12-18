package com.dku.junseo.hithere.presentation.auth.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dku.junseo.hithere.domain.usecase.auth.LoginUseCase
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
class LoginViewModel @Inject constructor(
    private val loginUseCase: LoginUseCase
) : ViewModel() {

    private val _viewState = MutableStateFlow(LoginViewState())
    val viewState: StateFlow<LoginViewState> = _viewState.asStateFlow()

    private val _events = MutableSharedFlow<LoginEvent>()
    val events: SharedFlow<LoginEvent> = _events.asSharedFlow()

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
                error = null
            )
        }
    }

    fun onLoginClick() {
        val state = _viewState.value

        // Client-side validation
        if (state.email.isBlank() || state.password.isBlank()) {
            _viewState.update { it.copy(error = "이메일과 비밀번호를 입력해주세요") }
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

        viewModelScope.launch {
            _viewState.update { it.copy(isLoading = true, error = null) }

            loginUseCase(
                email = state.email,
                password = state.password
            ).onSuccess { user ->
                _viewState.update { it.copy(isLoading = false, user = user) }
                _events.emit(LoginEvent.NavigateToHome(user))
            }.onFailure { error ->
                _viewState.update {
                    it.copy(
                        isLoading = false,
                        error = error.message ?: "로그인에 실패했습니다"
                    )
                }
                _events.emit(LoginEvent.ShowError(error.message ?: "로그인에 실패했습니다"))
            }
        }
    }

    fun onRegisterClick() {
        viewModelScope.launch {
            _events.emit(LoginEvent.NavigateToRegister)
        }
    }
}
