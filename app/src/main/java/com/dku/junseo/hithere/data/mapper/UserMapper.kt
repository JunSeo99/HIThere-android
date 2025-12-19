package com.dku.junseo.hithere.data.mapper

import com.dku.junseo.hithere.data.source.remote.dto.response.AuthLoginResponse
import com.dku.junseo.hithere.data.source.remote.dto.response.AuthRegisterResponse
import com.dku.junseo.hithere.domain.model.User

fun AuthRegisterResponse.toUser(): User {
    return User(
        id = userId,
        email = email,
        nickname = "",
        profileImage = null,
        studentId = "",
        createdAt = registeredAt
    )
}

fun AuthLoginResponse.toUser(email: String): User {
    return User(
        id = userId,
        email = email,
        nickname = "",
        profileImage = null,
        studentId = "",
        createdAt = loggedInAt
    )
}
