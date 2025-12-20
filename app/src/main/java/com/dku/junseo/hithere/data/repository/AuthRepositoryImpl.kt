package com.dku.junseo.hithere.data.repository

import com.dku.junseo.hithere.data.mapper.toUser
import com.dku.junseo.hithere.data.source.local.preferences.AuthPreferences
import com.dku.junseo.hithere.data.source.remote.api.AuthApi
import com.dku.junseo.hithere.data.source.remote.dto.request.LoginRequest
import com.dku.junseo.hithere.data.source.remote.dto.request.RefreshTokenRequest
import com.dku.junseo.hithere.data.source.remote.dto.request.RegisterRequest
import com.dku.junseo.hithere.domain.model.User
import com.dku.junseo.hithere.domain.repository.AuthRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val authApi: AuthApi,
    private val authPreferences: AuthPreferences
) : AuthRepository {

    override suspend fun register(
        email: String,
        password: String
    ): Result<User> {
        return try {
            val response = authApi.register(
                RegisterRequest(
                    email = email,
                    password = password
                )
            )

            if (!response.success || response.data == null) {
                return Result.failure(
                    Exception(response.error?.message ?: "회원가입에 실패했습니다")
                )
            }

            val data = response.data

            // Save tokens
            authPreferences.saveAuthToken(data.token)
            authPreferences.saveRefreshToken(data.refreshToken)
            authPreferences.saveUserId(data.userId)

            Result.success(data.toUser())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun login(
        email: String,
        password: String
    ): Result<User> {
        return try {
            // Backend login
            val response = authApi.login(
                LoginRequest(
                    email = email,
                    password = password
                )
            )

            if (!response.success || response.data == null) {
                return Result.failure(
                    Exception(response.error?.message ?: "로그인에 실패했습니다")
                )
            }

            val data = response.data

            // Save tokens
            authPreferences.saveAuthToken(data.token)
            authPreferences.saveRefreshToken(data.refreshToken)
            authPreferences.saveUserId(data.userId)

            Result.success(data.toUser(email))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun logout(): Result<Unit> {
        return try {
            authApi.logout()
            authPreferences.clear()
            Result.success(Unit)
        } catch (e: Exception) {
            // 로그아웃 API 실패해도 로컬 토큰은 지워야 함
            authPreferences.clear()
            Result.success(Unit)
        }
    }

    override suspend fun refreshToken(): Result<String> {
        return try {
            val refreshToken = authPreferences.getRefreshToken().first()
                ?: return Result.failure(Exception("리프레시 토큰이 없습니다"))

            val response = authApi.refreshToken(
                RefreshTokenRequest(refreshToken = refreshToken)
            )

            if (!response.success || response.data == null) {
                return Result.failure(
                    Exception(response.error?.message ?: "토큰 갱신에 실패했습니다")
                )
            }

            val data = response.data
            authPreferences.saveAuthToken(data.token)
            authPreferences.saveRefreshToken(data.refreshToken)
            Result.success(data.token)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getCurrentUser(): User? {
        return null
    }
}
