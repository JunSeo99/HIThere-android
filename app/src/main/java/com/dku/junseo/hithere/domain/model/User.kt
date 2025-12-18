package com.dku.junseo.hithere.domain.model

data class User(
    val id: String,
    val email: String,
    val nickname: String,
    val profileImage: String? = null,
    val studentId: String,
    val matchRadius: Int = 200,
    val createdAt: String
)