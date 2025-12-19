package com.dku.junseo.hithere.domain.repository

import com.dku.junseo.hithere.data.source.remote.dto.response.LocationUpdateResponse

interface UserRepository {
    suspend fun updateLocation(
        latitude: Double,
        longitude: Double,
        accuracy: Double
    ): Result<LocationUpdateResponse>
}
