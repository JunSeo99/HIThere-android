package com.dku.junseo.hithere.domain.usecase.match

import com.dku.junseo.hithere.domain.repository.MatchRepository
import javax.inject.Inject

class RequestMatchUseCase @Inject constructor(
    private val matchRepository: MatchRepository
) {
    suspend operator fun invoke(): Result<Boolean> {
        return matchRepository.requestMatch()
    }
}
