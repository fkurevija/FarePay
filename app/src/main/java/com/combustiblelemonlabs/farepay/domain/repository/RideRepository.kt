package com.combustiblelemonlabs.farepay.domain.repository

import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.RideStatus
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import kotlinx.coroutines.flow.StateFlow

/**
 * Repository interface for ride-related operations.
 *
 * Provides methods to create, retrieve, and update ride requests and their statuses.
 */
interface RideRepository {

    /**
     * Creates a new ride request.
     *
     * @param rideRequest the ride request to create
     * @return the created [RideRequest] with assigned ID
     */
    suspend fun createRideRequest(rideRequest: RideRequest): RideRequest

    /**
     * Retrieves a ride request by its ID.
     *
     * @param rideId the ID of the ride to retrieve
     * @return the [RideRequest] if found, otherwise null
     */
    suspend fun getRide(rideId: String): RideRequest?

    /**
     * Retrieves all ride requests.
     *
     * @return a list of [RideRequest]
     */
    suspend fun getRides(): List<RideRequest> = emptyList()

    /**
         * Clears all ride requests and cached ride statuses.
         *
         * Fakes may omit this; the production implementation overrides it.
         */
        suspend fun clearRides() = Unit

    /**
     * Accepts a proposed fare for a ride.
     *
     * @param rideId the ID of the ride
     * @param agreedFare the fare amount being accepted
     * @return the updated [RideRequest]
     */
    suspend fun acceptFare(rideId: String, agreedFare: Double): RideRequest

    /**
     * Updates the proposed fare of a pending ride request.
     *
     * @param rideId the ID of the ride
     * @param newFare the new proposed fare amount
     * @return the updated [RideRequest]
     */
    suspend fun updatePendingRideFare(rideId: String, newFare: Double): RideRequest

    /**
     * Submits a counter-offer during fare negotiation.
     *
     * @param rideId the ID of the ride
          * @param counterOffer the counter-offer amount
          * @param byRole the role submitting the counter-offer
          * @return the updated [RideRequest]
          */
         suspend fun submitCounterOffer(rideId: String, counterOffer: Double, byRole: SessionRole): RideRequest

    /**
     * Updates the status of a ride.
     *
     * @param rideId the ID of the ride
     * @param status the new status to set
     * @return the updated [RideStatus]
     */
    suspend fun updateRideStatus(rideId: String, status: String): RideStatus

    /**
     * Exposes the current ride status as a [StateFlow] for UI observation.
     *
     * @param rideId the ID of the ride to observe
     * @return a [StateFlow] emitting [RideStatus] updates
     */
    fun observeRideStatus(rideId: String): StateFlow<RideStatus>

    /**
     * Returns the driver profile associated with a ride — the single source for driver
     * display data (name, rating, vehicle) used by the status screen.
     *
     * @param rideId the ID of the ride
     * @return the [RideStatus] carrying the driver profile
     */
    fun getDriverProfile(rideId: String): RideStatus = RideStatus(
        rideId = rideId,
        status = "",
        driverName = "",
        driverRating = 0f,
        vehicleInfo = "",
        agreedFare = 0.0,
    )
}
