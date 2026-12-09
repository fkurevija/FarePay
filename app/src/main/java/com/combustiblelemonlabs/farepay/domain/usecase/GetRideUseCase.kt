package com.combustiblelemonlabs.farepay.domain.usecase

import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Use case for retrieving a ride request by its ID.
 *
 * Delegates to [RideRepository] to fetch the ride.
 */
class GetRideUseCase @Inject constructor(
    private val rideRepository: RideRepository,
) {

    /**
     * Executes the use case to get a ride request.
     *
     * @param rideId the ID of the ride to retrieve
     * @return the [RideRequest] if found, otherwise null
     */
    suspend operator fun invoke(rideId: String): RideRequest? =
        withContext(Dispatchers.Default) {
            rideRepository.getRide(rideId)
        }
}
