package com.dku.junseo.hithere.domain.usecase.room

import com.dku.junseo.hithere.data.source.remote.dto.response.RoomSummaryResponse
import com.dku.junseo.hithere.domain.repository.RoomRepository
import javax.inject.Inject

class ListRoomsUseCase @Inject constructor(
    private val roomRepository: RoomRepository
) {
    suspend operator fun invoke(): Result<List<RoomSummaryResponse>> {
        return roomRepository.listRooms()
    }
}
