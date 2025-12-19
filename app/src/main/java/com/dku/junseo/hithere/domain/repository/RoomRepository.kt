package com.dku.junseo.hithere.domain.repository

import com.dku.junseo.hithere.data.source.remote.dto.response.RoomSummaryResponse

interface RoomRepository {
    suspend fun listRooms(): Result<List<RoomSummaryResponse>>
}
