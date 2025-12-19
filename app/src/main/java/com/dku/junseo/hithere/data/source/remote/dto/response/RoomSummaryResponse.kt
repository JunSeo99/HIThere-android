package com.dku.junseo.hithere.data.source.remote.dto.response

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class RoomSummaryResponse(
    val roomId: String,
    val otherUserId: String,
    val otherNickname: String,
    val unreadCount: Long,
    val lastMessage: String? = null,
    val lastMessageAt: String,
    val updatedAt: String
)
