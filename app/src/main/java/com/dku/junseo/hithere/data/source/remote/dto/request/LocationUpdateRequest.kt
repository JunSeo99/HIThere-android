package com.dku.junseo.hithere.data.source.remote.dto.request

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LocationUpdateRequest(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Double
)
