package com.combustiblelemonlabs.farepay.domain.usecase

import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Use case for accepting a proposed fare.
 *
 * Delegates to [RideRepository] to record the fare acceptance.
 */
class AcceptFareUseCase @Inject constructor(
    private val rideRepository: RideRepository,
) {

    /**
     * Executes the use case to accept a fare.
     *
     * @param rideId the ID of the ride
     * @param agreedFare the fare amount being accepted
     * @return the updated [RideRequest]
     */
    suspend operator fun invoke(rideId: String, agreedFare: Double): RideRequest =
        withContext(Dispatchers.Default) {
            rideRepository.acceptFare(rideId, agreedFare)
        }
}
