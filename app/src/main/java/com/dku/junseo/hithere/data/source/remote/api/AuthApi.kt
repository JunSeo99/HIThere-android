package com.dku.junseo.hithere.data.source.remote.api

import com.dku.junseo.hithere.data.source.remote.dto.request.LoginRequest
import com.dku.junseo.hithere.data.source.remote.dto.request.RefreshTokenRequest
import com.dku.junseo.hithere.data.source.remote.dto.request.RegisterRequest
import com.dku.junseo.hithere.data.source.remote.dto.response.ApiResponse
import com.dku.junseo.hithere.data.source.remote.dto.response.AuthLoginResponse
import com.dku.junseo.hithere.data.source.remote.dto.response.AuthRefreshTokenResponse
import com.dku.junseo.hithere.data.source.remote.dto.response.AuthRegisterResponse
import retrofit2.http.Body
import retrofit2.http.POST

interface AuthApi {

    @POST("api/v1/auth/login")
    suspend fun login(
        @Body request: LoginRequest
    ): ApiResponse<AuthLoginResponse>

    @POST("api/v1/auth/register")
    suspend fun register(
        @Body request: RegisterRequest
    ): ApiResponse<AuthRegisterResponse>

    @POST("api/v1/auth/refresh")
    suspend fun refreshToken(
        @Body request: RefreshTokenRequest
    ): ApiResponse<AuthRefreshTokenResponse>

    @POST("api/v1/auth/logout")
    suspend fun logout()
}
