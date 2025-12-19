package com.dku.junseo.hithere.data.source.remote

import com.dku.junseo.hithere.data.source.local.preferences.AuthPreferences
import com.dku.junseo.hithere.data.source.remote.api.AuthApi
import com.dku.junseo.hithere.data.source.remote.dto.request.RefreshTokenRequest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import javax.inject.Inject

class AuthAuthenticator @Inject constructor(
    private val authPreferences: AuthPreferences,
    private val refreshAuthApi: AuthApi
) : Authenticator {
    override fun authenticate(route: Route?, response: Response): Request? {
        if (responseCount(response) >= 2) {
            return null
        }

        val refreshToken = runBlocking { authPreferences.getRefreshToken().first() }
            ?: return null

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
        } ?: return null

        return response.request.newBuilder()
            .header("Authorization", "Bearer $newToken")
            .build()
    }

    private fun responseCount(response: Response): Int {
        var result = 1
        var priorResponse = response.priorResponse
        while (priorResponse != null) {
            result++
            priorResponse = priorResponse.priorResponse
        }
        return result
    }
}
