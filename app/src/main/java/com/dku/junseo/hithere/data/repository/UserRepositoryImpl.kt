package com.dku.junseo.hithere.data.repository

import com.dku.junseo.hithere.data.source.remote.api.UserApi
import com.dku.junseo.hithere.data.source.remote.dto.request.LocationUpdateRequest
import com.dku.junseo.hithere.data.source.remote.dto.response.LocationUpdateResponse
import com.dku.junseo.hithere.domain.repository.UserRepository
import javax.inject.Inject

class UserRepositoryImpl @Inject constructor(
    private val userApi: UserApi
) : UserRepository {
    override suspend fun updateLocation(
        latitude: Double,
        longitude: Double,
        accuracy: Double
    ): Result<LocationUpdateResponse> {
        return try {
            val response = userApi.updateLocation(
                LocationUpdateRequest(
                    latitude = latitude,
                    longitude = longitude,
                    accuracy = accuracy
                )
            )

            if (!response.success || response.data == null) {
                return Result.failure(
                    Exception(response.error?.message ?: "위치 업데이트에 실패했습니다")
                )
            }

            Result.success(response.data)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
