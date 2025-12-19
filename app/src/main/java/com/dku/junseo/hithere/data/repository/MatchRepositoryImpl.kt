package com.dku.junseo.hithere.data.repository

import com.dku.junseo.hithere.data.source.remote.api.RoomApi
import com.dku.junseo.hithere.domain.repository.MatchRepository
import javax.inject.Inject

class MatchRepositoryImpl @Inject constructor(
    private val roomApi: RoomApi
) : MatchRepository {
    override suspend fun requestMatch(): Result<Boolean> {
        return try {
            val response = roomApi.match()
            if (!response.success || response.data == null) {
                return Result.failure(
                    Exception(response.error?.message ?: "매칭에 실패했습니다")
                )
            }

            Result.success(response.data.matched)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
