package com.dku.junseo.hithere.di

import com.dku.junseo.hithere.data.source.local.preferences.AuthPreferences
import com.dku.junseo.hithere.data.source.remote.ChatSocketManager
import com.dku.junseo.hithere.domain.usecase.room.GetMessagesUseCase
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ActivityComponent

@EntryPoint
@InstallIn(ActivityComponent::class)
interface ChatRoomViewModelEntryPoint {
    fun getMessagesUseCase(): GetMessagesUseCase
    fun chatSocketManager(): ChatSocketManager
    fun authPreferences(): AuthPreferences
}
