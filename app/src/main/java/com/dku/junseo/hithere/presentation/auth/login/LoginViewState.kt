package com.dku.junseo.hithere.presentation.auth.login

import com.dku.junseo.hithere.domain.model.User

data class LoginViewState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val user: User? = null,
    val isEmailValid: Boolean = true,
    val isPasswordValid: Boolean = true
)

sealed class LoginEvent {
    data class ShowError(val message: String) : LoginEvent()
    data class NavigateToHome(val user: User) : LoginEvent()
    object NavigateToRegister : LoginEvent()
}
