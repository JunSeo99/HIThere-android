package com.dku.junseo.hithere.data.source.remote

import com.dku.junseo.hithere.data.source.local.preferences.AuthPreferences
import com.dku.junseo.hithere.data.source.remote.api.AuthApi
import com.dku.junseo.hithere.data.source.remote.dto.request.RefreshTokenRequest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.Response
import javax.inject.Inject

class RefreshOnForbiddenInterceptor @Inject constructor(
    private val authPreferences: AuthPreferences,
    private val refreshAuthApi: AuthApi
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)

        if (response.code != 403) {
            return response
        }

        if (request.header(RETRY_HEADER) != null) {
            return response
        }

        // refresh, logout, register, login 엔드포인트는 재시도 제외
        if (request.url.encodedPath.contains("/api/v1/auth/refresh") ||
            request.url.encodedPath.contains("/api/v1/auth/logout") ||
            request.url.encodedPath.contains("/api/v1/auth/register") ||
            request.url.encodedPath.contains("/api/v1/auth/login")
        ) {
            return response
        }

        val refreshToken = runBlocking { authPreferences.getRefreshToken().first() }
            ?: return response

        val newToken = runBlocking {
            val refreshResponse = refreshAuthApi.refreshToken(
                RefreshTokenRequest(refreshToken = refreshToken)
            )

            if (!refreshResponse.success || refreshResponse.data == null) {
                return@runBlocking null
            }

            val data = refreshResponse.data
            authPreferences.saveAuthToken(data.token)
            authPreferences.saveRefreshToken(data.refreshToken)
            data.token
        } ?: return response

        response.close()

        val newRequest = request.newBuilder()
            .header("Authorization", "Bearer $newToken")
            .header(RETRY_HEADER, "1")
            .build()

        return chain.proceed(newRequest)
    }

    private companion object {
        const val RETRY_HEADER = "X-Auth-Retry"
    }
}
