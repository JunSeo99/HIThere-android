package com.dku.junseo.hithere.domain.repository

interface MatchRepository {
    suspend fun requestMatch(): Result<Boolean>
}
