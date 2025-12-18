package com.dku.junseo.hithere.data.source.remote.api

import com.dku.junseo.hithere.data.source.remote.dto.request.LoginRequest
import com.dku.junseo.hithere.data.source.remote.dto.request.RegisterRequest
import com.dku.junseo.hithere.data.source.remote.dto.response.LoginResponse
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApi {

    @POST("api/v1/auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): LoginResponse

    @POST("api/v1/auth/register")
    suspend fun register(
        @Body request: RegisterRequest
    ): LoginResponse

    @POST("api/v1/auth/refresh")
    suspend fun refreshToken(): LoginResponse

    @POST("api/v1/auth/logout")
    suspend fun logout()
}
