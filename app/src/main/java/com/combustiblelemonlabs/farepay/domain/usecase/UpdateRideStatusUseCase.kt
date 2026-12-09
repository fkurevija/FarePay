package com.combustiblelemonlabs.farepay.domain.usecase

import com.combustiblelemonlabs.farepay.domain.model.RideStatus
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Use case for updating the status of a ride.
 *
 * Delegates to [RideRepository] to persist the status change.
 */
class UpdateRideStatusUseCase @Inject constructor(
    private val rideRepository: RideRepository,
) {

    /**
     * Executes the use case to update a ride status.
     *
     * @param rideId the ID of the ride
     * @param status the new status to set
     * @return the updated [RideStatus]
     */
    suspend operator fun invoke(rideId: String, status: String): RideStatus =
        withContext(Dispatchers.Default) {
            rideRepository.updateRideStatus(rideId, status)
        }
}
