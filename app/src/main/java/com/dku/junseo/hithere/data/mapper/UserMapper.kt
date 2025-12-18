package com.dku.junseo.hithere.data.mapper

import com.dku.junseo.hithere.data.source.remote.dto.response.LoginResponse
import com.dku.junseo.hithere.domain.model.User

fun LoginResponse.toUser(): User {
    return User(
        id = userId,
        email = email,
        nickname = nickname,
        profileImage = profileImage,
        studentId = studentId,
        createdAt = createdAt
    )
}
