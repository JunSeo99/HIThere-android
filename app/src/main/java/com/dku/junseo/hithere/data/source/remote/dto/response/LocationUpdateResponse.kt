package com.dku.junseo.hithere.data.source.remote.dto.response

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LocationUpdateResponse(
    val updated: Boolean,
    val nearbyCount: Int,
    val existingRoomCount: Long,
    val timestamp: String
)
