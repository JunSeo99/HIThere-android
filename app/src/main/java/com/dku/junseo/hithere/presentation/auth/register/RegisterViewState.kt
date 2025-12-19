package com.dku.junseo.hithere.presentation.auth.register

import com.dku.junseo.hithere.domain.model.User

data class RegisterViewState(
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    val user: User? = null,
    val isEmailValid: Boolean = true,
    val isPasswordValid: Boolean = true,
    val isConfirmValid: Boolean = true
)

sealed class RegisterEvent {
    data class ShowError(val message: String) : RegisterEvent()
    object NavigateToLogin : RegisterEvent()
    object NavigateToHome : RegisterEvent()
}
