package com.dku.junseo.hithere.data.source.remote.api

import com.dku.junseo.hithere.data.source.remote.dto.request.LocationUpdateRequest
import com.dku.junseo.hithere.data.source.remote.dto.response.ApiResponse
import com.dku.junseo.hithere.data.source.remote.dto.response.LocationUpdateResponse
import retrofit2.http.Body
import retrofit2.http.PUT

interface UserApi {
    @PUT("api/v1/users/me/location")
    suspend fun updateLocation(
        @Body request: LocationUpdateRequest
    ): ApiResponse<LocationUpdateResponse>
}
