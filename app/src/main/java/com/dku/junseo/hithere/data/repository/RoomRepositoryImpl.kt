package com.dku.junseo.hithere.data.repository

import com.dku.junseo.hithere.data.source.remote.api.RoomApi
import com.dku.junseo.hithere.data.source.remote.dto.response.RoomSummaryResponse
import com.dku.junseo.hithere.domain.repository.RoomRepository
import javax.inject.Inject

class RoomRepositoryImpl @Inject constructor(
    private val roomApi: RoomApi
) : RoomRepository {
    override suspend fun listRooms(): Result<List<RoomSummaryResponse>> {
        return try {
            val response = roomApi.listRooms()
            if (!response.success || response.data == null) {
                return Result.failure(
                    Exception(response.error?.message ?: "채팅 목록 조회에 실패했습니다")
                )
            }

            Result.success(response.data)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
