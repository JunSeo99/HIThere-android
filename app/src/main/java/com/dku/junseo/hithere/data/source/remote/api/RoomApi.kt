package com.dku.junseo.hithere.data.source.remote.api

import com.dku.junseo.hithere.data.source.remote.dto.response.ApiResponse
import com.dku.junseo.hithere.data.source.remote.dto.response.MatchResponse
import com.dku.junseo.hithere.data.source.remote.dto.response.RoomSummaryResponse
import retrofit2.http.GET
import retrofit2.http.POST

interface RoomApi {
    @GET("api/v1/rooms")
    suspend fun listRooms(): ApiResponse<List<RoomSummaryResponse>>

    @POST("api/v1/rooms/match")
    suspend fun match(): ApiResponse<MatchResponse>
}
