package com.combustiblelemonlabs.farepay.domain.usecase

import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Use case for submitting a counter-offer during fare negotiation.
 *
 * Delegates to [RideRepository] to record the counter-offer.
 */
class SubmitCounterOfferUseCase @Inject constructor(
    private val rideRepository: RideRepository,
) {

    /**
     * Executes the use case to submit a counter-offer.
     *
     * @param rideId the ID of the ride
     * @param counterOffer the counter-offer amount
     * @return the updated [RideRequest]
     */
    suspend operator fun invoke(rideId: String, counterOffer: Double): RideRequest =
        withContext(Dispatchers.Default) {
            rideRepository.submitCounterOffer(rideId, counterOffer)
        }
}
