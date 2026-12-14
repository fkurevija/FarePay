package com.combustiblelemonlabs.farepay.domain.usecase

import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Use case for updating the proposed fare rate of a pending ride request.
 *
 * Enforces the domain rule that only pending ride requests can be updated.
 * Throws [IllegalStateException] if the ride is in an accepted, matched, or completed state.
 */
class UpdatePendingRideFareUseCase @Inject constructor(
    private val rideRepository: RideRepository,
) {

    /**
     * Updates the proposed fare for a pending ride request.
     *
     * @param rideId the unique identifier of the ride request
     * @param newFare the new proposed fare amount
     * @return the updated [RideRequest]
     */
    suspend operator fun invoke(rideId: String, newFare: Double): RideRequest =
        withContext(Dispatchers.Default) {
            rideRepository.updatePendingRideFare(rideId, newFare)
        }
}
