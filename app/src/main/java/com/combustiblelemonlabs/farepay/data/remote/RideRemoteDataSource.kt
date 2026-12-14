package com.combustiblelemonlabs.farepay.data.remote

import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.RideStatus
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Port for remote ride data operations.
 *
 * This is the seam through which ride requests will eventually travel between
 * devices. The default implementation throws [UnsupportedOperationException]
 * so that [FarePayRideRepository] can fall back to its in-memory cache until a
 * real backend is wired up.
 */
interface RideRemoteDataSource {

    suspend fun createRideRequest(rideRequest: RideRequest): RideRequest

    suspend fun getRide(rideId: String): RideRequest?

    suspend fun getRides(): List<RideRequest>

    suspend fun acceptFare(rideId: String, agreedFare: Double): RideRequest

    suspend fun updatePendingRideFare(rideId: String, newFare: Double): RideRequest

    suspend fun submitCounterOffer(
        rideId: String,
        counterOffer: Double,
        byRole: SessionRole,
    ): RideRequest

    suspend fun updateRideStatus(rideId: String, status: String): RideStatus

    /**
     * Observes ride changes from the remote source. Emits a [RideRequest] whenever a ride
     * is created, updated, or deleted in the backend, enabling cross-device sync.
     */
    fun observeRideChanges(): Flow<RideRequest>
}

/**
 * Default [RideRemoteDataSource] that is not yet connected to a backend.
 *
 * Every method throws [UnsupportedOperationException]. [FarePayRideRepository]
 * catches this and falls back to its local in-memory cache, preserving current
 * behavior until a real backend is implemented.
 */
class DefaultRideRemoteDataSource @Inject constructor() : RideRemoteDataSource {

    override suspend fun createRideRequest(rideRequest: RideRequest): RideRequest =
        throw UnsupportedOperationException("Remote ride source not yet implemented")

    override suspend fun getRide(rideId: String): RideRequest? =
        throw UnsupportedOperationException("Remote ride source not yet implemented")

    override suspend fun getRides(): List<RideRequest> =
        throw UnsupportedOperationException("Remote ride source not yet implemented")

    override suspend fun acceptFare(rideId: String, agreedFare: Double): RideRequest =
        throw UnsupportedOperationException("Remote ride source not yet implemented")

    override suspend fun updatePendingRideFare(rideId: String, newFare: Double): RideRequest =
        throw UnsupportedOperationException("Remote ride source not yet implemented")

    override suspend fun submitCounterOffer(
        rideId: String,
        counterOffer: Double,
        byRole: SessionRole,
    ): RideRequest =
        throw UnsupportedOperationException("Remote ride source not yet implemented")

    override suspend fun updateRideStatus(rideId: String, status: String): RideStatus =
        throw UnsupportedOperationException("Remote ride source not yet implemented")

    override fun observeRideChanges(): Flow<RideRequest> = kotlinx.coroutines.flow.emptyFlow()
}