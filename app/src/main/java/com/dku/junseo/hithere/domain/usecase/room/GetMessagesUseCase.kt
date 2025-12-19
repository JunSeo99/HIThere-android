package com.dku.junseo.hithere.domain.usecase.room

import com.dku.junseo.hithere.data.source.remote.dto.response.MessagePageResponse
import com.dku.junseo.hithere.domain.repository.RoomRepository
import javax.inject.Inject

class GetMessagesUseCase @Inject constructor(
    private val roomRepository: RoomRepository
) {
    suspend operator fun invoke(
        roomId: String,
        cursor: String? = null,
        size: Int = 50,
        markRead: Boolean = true
    ): Result<MessagePageResponse> {
        return roomRepository.getMessages(roomId, cursor, size, markRead)
    }
}
