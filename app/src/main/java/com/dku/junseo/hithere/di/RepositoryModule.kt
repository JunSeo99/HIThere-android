package com.dku.junseo.hithere.di

import com.dku.junseo.hithere.data.repository.AuthRepositoryImpl
import com.dku.junseo.hithere.data.repository.MatchRepositoryImpl
import com.dku.junseo.hithere.data.repository.RoomRepositoryImpl
import com.dku.junseo.hithere.data.repository.UserRepositoryImpl
import com.dku.junseo.hithere.domain.repository.AuthRepository
import com.dku.junseo.hithere.domain.repository.MatchRepository
import com.dku.junseo.hithere.domain.repository.RoomRepository
import com.dku.junseo.hithere.domain.repository.UserRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        impl: AuthRepositoryImpl
    ): AuthRepository

    @Binds
    @Singleton
    abstract fun bindUserRepository(
        impl: UserRepositoryImpl
    ): UserRepository

    @Binds
    @Singleton
    abstract fun bindMatchRepository(
        impl: MatchRepositoryImpl
    ): MatchRepository

    @Binds
    @Singleton
    abstract fun bindRoomRepository(
        impl: RoomRepositoryImpl
    ): RoomRepository
}
