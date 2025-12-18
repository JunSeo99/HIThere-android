package com.dku.junseo.hithere.domain.repository

import com.dku.junseo.hithere.domain.model.User

interface AuthRepository {
    suspend fun register(
        email: String,
        password: String,
        nickname: String,
        studentId: String
    ): Result<User>

    suspend fun login(
        email: String,
        password: String
    ): Result<User>

    suspend fun logout(): Result<Unit>

    suspend fun refreshToken(): Result<String>

    suspend fun getCurrentUser(): User?
}