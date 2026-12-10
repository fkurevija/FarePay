package com.combustiblelemonlabs.farepay.domain.usecase

import com.combustiblelemonlabs.farepay.domain.repository.NegotiationRepository
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import javax.inject.Inject

/**
 * Clears all ride and negotiation records from the in-memory stores.
 *
 * Completed trip history is deliberately not touched: it lives in [com.combustiblelemonlabs.farepay.domain.repository.RideHistoryRepository].
 */
class ClearSessionDataUseCase @Inject constructor(
    private val rideRepository: RideRepository,
    private val negotiationRepository: NegotiationRepository,
) {
    suspend operator fun invoke() {
        rideRepository.clearRides()
        negotiationRepository.clearNegotiations()
    }
}