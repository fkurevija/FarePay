package com.combustiblelemonlabs.farepay.domain.usecase

import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Use case for creating a new ride request.
 *
 * Delegates to [RideRepository] to persist the ride request.
 */
class CreateRideRequestUseCase @Inject constructor(
    private val rideRepository: RideRepository,
) {

    /**
     * Executes the use case to create a ride request.
     *
     * @param rideRequest the ride request to create
     * @return the created [RideRequest]
     */
    suspend operator fun invoke(rideRequest: RideRequest): RideRequest =
        withContext(Dispatchers.Default) {
            rideRepository.createRideRequest(rideRequest)
        }
}
