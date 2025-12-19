package com.dku.junseo.hithere.di

import com.dku.junseo.hithere.data.source.local.preferences.AuthPreferences
import com.dku.junseo.hithere.data.source.remote.AuthAuthenticator
import com.dku.junseo.hithere.data.source.remote.AuthInterceptor
import com.dku.junseo.hithere.data.source.remote.ChatSocketManager
import com.dku.junseo.hithere.data.source.remote.RefreshOnForbiddenInterceptor
import com.dku.junseo.hithere.data.source.remote.api.AuthApi
import com.dku.junseo.hithere.data.source.remote.api.RoomApi
import com.dku.junseo.hithere.data.source.remote.api.UserApi
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(
        authPreferences: AuthPreferences,
        authAuthenticator: AuthAuthenticator,
        refreshOnForbiddenInterceptor: RefreshOnForbiddenInterceptor
    ): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(authPreferences))
            .addInterceptor(refreshOnForbiddenInterceptor)
            .authenticator(authAuthenticator)
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BODY
                }
            )
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    @Named("NoAuth")
    fun provideNoAuthOkHttpClient(): OkHttpClient {
        return OkHttpClient.Builder()
            .addInterceptor(
                HttpLoggingInterceptor().apply {
                    level = HttpLoggingInterceptor.Level.BODY
                }
            )
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideMoshi(): Moshi {
        return Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(
        okHttpClient: OkHttpClient,
        moshi: Moshi
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl("http://10.0.2.2:8080/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    @Provides
    @Singleton
    @Named("RefreshRetrofit")
    fun provideRefreshRetrofit(
        @Named("NoAuth") okHttpClient: OkHttpClient,
        moshi: Moshi
    ): Retrofit {
        return Retrofit.Builder()
            .baseUrl("http://10.0.2.2:8080/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    @Provides
    @Singleton
    fun provideAuthApi(retrofit: Retrofit): AuthApi {
        return retrofit.create(AuthApi::class.java)
    }

    @Provides
    @Singleton
    @Named("RefreshApi")
    fun provideRefreshAuthApi(
        @Named("RefreshRetrofit") retrofit: Retrofit
    ): AuthApi {
        return retrofit.create(AuthApi::class.java)
    }

    @Provides
    @Singleton
    fun provideUserApi(retrofit: Retrofit): UserApi {
        return retrofit.create(UserApi::class.java)
    }

    @Provides
    @Singleton
    fun provideRoomApi(retrofit: Retrofit): RoomApi {
        return retrofit.create(RoomApi::class.java)
    }

    @Provides
    @Singleton
    fun provideChatSocketManager(
        okHttpClient: OkHttpClient,
        authPreferences: AuthPreferences
    ): ChatSocketManager {
        return ChatSocketManager(okHttpClient, authPreferences)
    }

    @Provides
    @Singleton
    fun provideAuthAuthenticator(
        authPreferences: AuthPreferences,
        @Named("RefreshApi") refreshAuthApi: AuthApi
    ): AuthAuthenticator {
        return AuthAuthenticator(authPreferences, refreshAuthApi)
    }

    @Provides
    @Singleton
    fun provideRefreshOnForbiddenInterceptor(
        authPreferences: AuthPreferences,
        @Named("RefreshApi") refreshAuthApi: AuthApi
    ): RefreshOnForbiddenInterceptor {
        return RefreshOnForbiddenInterceptor(authPreferences, refreshAuthApi)
    }
}
