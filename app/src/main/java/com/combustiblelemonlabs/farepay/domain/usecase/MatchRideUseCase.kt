package com.combustiblelemonlabs.farepay.domain.usecase

import com.combustiblelemonlabs.farepay.domain.model.NegotiationState
import com.combustiblelemonlabs.farepay.domain.repository.NegotiationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Use case for matching a ride request with an available driver.
 *
 * Delegates to [NegotiationRepository] to perform the driver matching.
 */
class MatchRideUseCase @Inject constructor(
    private val negotiationRepository: NegotiationRepository,
) {

    /**
     * Executes the use case to match a ride with a driver.
     *
     * @param rideId the ID of the ride to match
     * @return the matched [NegotiationState] with driver assignment
     */
    suspend operator fun invoke(rideId: String): NegotiationState =
        withContext(Dispatchers.Default) {
            negotiationRepository.matchRide(rideId)
        }
}
