package com.dku.junseo.hithere.data.repository

import com.dku.junseo.hithere.data.mapper.toUser
import com.dku.junseo.hithere.data.source.local.preferences.AuthPreferences
import com.dku.junseo.hithere.data.source.remote.api.AuthApi
import com.dku.junseo.hithere.data.source.remote.dto.request.LoginRequest
import com.dku.junseo.hithere.data.source.remote.dto.request.RegisterRequest
import com.dku.junseo.hithere.domain.model.User
import com.dku.junseo.hithere.domain.repository.AuthRepository
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

class AuthRepositoryImpl @Inject constructor(
    private val authApi: AuthApi,
    private val authPreferences: AuthPreferences,
    private val firebaseAuth: FirebaseAuth
) : AuthRepository {

    override suspend fun register(
        email: String,
        password: String,
        nickname: String,
        studentId: String
    ): Result<User> {
        return try {
            // 1. Firebase Authentication
            val firebaseResult = firebaseAuth
                .createUserWithEmailAndPassword(email, password)
                .await()

            val firebaseUid = firebaseResult.user?.uid
                ?: return Result.failure(Exception("Firebase UID is null"))

            // 2. Send email verification
            firebaseResult.user?.sendEmailVerification()?.await()

            // 3. Get ID Token
            val idToken = firebaseResult.user?.getIdToken(false)?.await()?.token
                ?: return Result.failure(Exception("ID Token is null"))

            // 4. Register in backend
            val response = authApi.register(
                RegisterRequest(
                    firebaseUid = firebaseUid,
                    email = email,
                    nickname = nickname,
                    studentId = studentId,
                    idToken = idToken
                )
            )

            // 5. Save tokens
            authPreferences.saveAuthToken(response.token)
            authPreferences.saveRefreshToken(response.refreshToken)
            authPreferences.saveUserId(response.userId)

            Result.success(response.toUser())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun login(
        email: String,
        password: String
    ): Result<User> {
        return try {
            // 1. Firebase Authentication
            val firebaseResult = firebaseAuth
                .signInWithEmailAndPassword(email, password)
                .await()

            if (firebaseResult.user?.isEmailVerified == false) {
                return Result.failure(Exception("이메일 인증이 필요합니다"))
            }

            // 2. Backend login
            val response = authApi.login(
                LoginRequest(
                    email = email,
                    password = password
                )
            )

            // 3. Save tokens
            authPreferences.saveAuthToken(response.token)
            authPreferences.saveRefreshToken(response.refreshToken)
            authPreferences.saveUserId(response.userId)

            Result.success(response.toUser())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun logout(): Result<Unit> {
        return try {
            authApi.logout()
            firebaseAuth.signOut()
            authPreferences.clear()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun refreshToken(): Result<String> {
        return try {
            val response = authApi.refreshToken()
            authPreferences.saveAuthToken(response.token)
            authPreferences.saveRefreshToken(response.refreshToken)
            Result.success(response.token)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getCurrentUser(): User? {
        val firebaseUser = firebaseAuth.currentUser
        return firebaseUser?.let {
            User(
                id = it.uid,
                email = it.email ?: "",
                nickname = it.displayName ?: "",
                profileImage = it.photoUrl?.toString(),
                studentId = "",
                createdAt = ""
            )
        }
    }
}
