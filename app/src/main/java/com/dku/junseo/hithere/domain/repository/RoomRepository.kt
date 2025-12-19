package com.dku.junseo.hithere.domain.repository

import com.dku.junseo.hithere.data.source.remote.dto.response.MessagePageResponse
import com.dku.junseo.hithere.data.source.remote.dto.response.RoomSummaryResponse

interface RoomRepository {
    suspend fun listRooms(): Result<List<RoomSummaryResponse>>
    suspend fun getMessages(
        roomId: String,
        cursor: String? = null,
        size: Int = 50,
        markRead: Boolean = true
    ): Result<MessagePageResponse>
}
