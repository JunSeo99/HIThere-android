package com.dku.junseo.hithere.data.source.remote.dto.response

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class MessageResponse(
    val messageId: String,
    val roomId: String,
    val senderId: String?,  // 공지인 경우 null
    val type: String,
    val content: String,
    val unreadCount: Int,  // 읽지 않은 수
    val createdAt: String
)

@JsonClass(generateAdapter = true)
data class MessagePageResponse(
    val roomId: String,
    val size: Int,
    val nextCursor: String?,
    val hasMore: Boolean,
    val messages: List<MessageResponse>
)
