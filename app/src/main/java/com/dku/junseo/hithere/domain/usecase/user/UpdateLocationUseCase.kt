package com.dku.junseo.hithere.domain.usecase.user

import com.dku.junseo.hithere.data.source.remote.dto.response.LocationUpdateResponse
import com.dku.junseo.hithere.domain.repository.UserRepository
import javax.inject.Inject

class UpdateLocationUseCase @Inject constructor(
    private val userRepository: UserRepository
) {
    suspend operator fun invoke(
        latitude: Double,
        longitude: Double,
        accuracy: Double
    ): Result<LocationUpdateResponse> {
        return userRepository.updateLocation(latitude, longitude, accuracy)
    }
}
