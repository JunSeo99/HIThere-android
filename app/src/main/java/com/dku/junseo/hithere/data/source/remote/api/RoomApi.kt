package com.dku.junseo.hithere.data.source.remote.api

import com.dku.junseo.hithere.data.source.remote.dto.response.ApiResponse
import com.dku.junseo.hithere.data.source.remote.dto.response.MatchResponse
import com.dku.junseo.hithere.data.source.remote.dto.response.MessagePageResponse
import com.dku.junseo.hithere.data.source.remote.dto.response.RoomSummaryResponse
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface RoomApi {
    @GET("api/v1/rooms")
    suspend fun listRooms(): ApiResponse<List<RoomSummaryResponse>>

    @POST("api/v1/rooms/match")
    suspend fun match(): ApiResponse<MatchResponse>

    @GET("api/v1/rooms/{roomId}/messages")
    suspend fun getMessages(
        @Path("roomId") roomId: String,
        @Query("cursor") cursor: String? = null,
        @Query("size") size: Int = 50,
        @Query("markRead") markRead: Boolean = true
    ): ApiResponse<MessagePageResponse>
}
