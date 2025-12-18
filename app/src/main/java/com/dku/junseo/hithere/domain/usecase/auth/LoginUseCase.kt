package com.dku.junseo.hithere.domain.usecase.auth

import com.dku.junseo.hithere.domain.model.User
import com.dku.junseo.hithere.domain.repository.AuthRepository
import javax.inject.Inject

class LoginUseCase @Inject constructor(
    private val authRepository: AuthRepository
) {
    suspend operator fun invoke(
        email: String,
        password: String
    ): Result<User> {
        // Email validation
        if (!email.endsWith("@dankook.ac.kr")) {
            return Result.failure(IllegalArgumentException("단국대 이메일(@dankook.ac.kr)을 사용해주세요"))
        }

        if (email.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("이메일과 비밀번호를 입력해주세요"))
        }

        if (password.length < 6) {
            return Result.failure(IllegalArgumentException("비밀번호는 최소 6자 이상이어야 합니다"))
        }

        return authRepository.login(email, password)
    }
}
