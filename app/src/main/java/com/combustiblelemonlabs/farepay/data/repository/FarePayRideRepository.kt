package com.combustiblelemonlabs.farepay.data.repository

import android.util.Log
import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.RideStatus
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

/**
 * Hilt-injected implementation of [RideRepository].
 *
 * Simulates network calls using [kotlinx.coroutines.delay] and maintains an in-memory
 * cache of ride requests and their statuses.
 */
@Singleton
class FarePayRideRepository @Inject constructor() : RideRepository {

    private companion object {
        const val TAG = "FarePayRideRepository"
        private const val NETWORK_DELAY_MS = 800L
    }

    private val _rides = ConcurrentHashMap<String, RideRequest>()
    private val _rideStatusFlows = ConcurrentHashMap<String, MutableStateFlow<RideStatus>>()

    /** Single source for the sample/mock driver shown on the status screen. */
    private val sampleDriver = RideStatus(
        rideId = "",
        status = "",
        driverName = "Driver Alex",
        driverRating = 4.8f,
        vehicleInfo = "Toyota Camry · ABC-1234",
        agreedFare = 0.0,
    )

    override suspend fun createRideRequest(rideRequest: RideRequest): RideRequest {
        Log.d(TAG, "Creating ride request: ${rideRequest.id}")
        simulateNetworkDelay()
        _rides[rideRequest.id] = rideRequest
        return rideRequest
    }

    override suspend fun getRide(rideId: String): RideRequest? {
        Log.d(TAG, "Fetching ride: $rideId")
        simulateNetworkDelay()
        return _rides[rideId]
    }

    override suspend fun getRides(): List<RideRequest> {
            Log.d(TAG, "Fetching all rides")
            simulateNetworkDelay()
            return _rides.values.toList()
        }

        override suspend fun clearRides() {
            Log.d(TAG, "Clearing all rides")
            _rides.clear()
            _rideStatusFlows.clear()
        }

    override suspend fun acceptFare(rideId: String, agreedFare: Double): RideRequest {
        Log.d(TAG, "Accepting fare for ride: $rideId, agreedFare: $agreedFare")
        simulateNetworkDelay()
        val ride = _rides[rideId] ?: throw IllegalStateException("Ride not found: $rideId")
        val updated = ride.copy(status = "ACCEPTED", proposedFare = agreedFare)
        _rides[rideId] = updated
        return updated
    }

    override suspend fun submitCounterOffer(rideId: String, counterOffer: Double, byRole: SessionRole): RideRequest {
            Log.d(TAG, "Submitting counter-offer for ride: $rideId, counterOffer: $counterOffer, by: $byRole")
            simulateNetworkDelay()
            val ride = _rides[rideId] ?: throw IllegalStateException("Ride not found: $rideId")
            val updated = ride.copy(
                status = "COUNTER_OFFERED",
                proposedFare = counterOffer,
                counterOfferedBy = byRole,
            )
            _rides[rideId] = updated
            return updated
        }

    override suspend fun updateRideStatus(rideId: String, status: String): RideStatus {
        Log.d(TAG, "Updating ride status: $rideId -> $status")
        simulateNetworkDelay()
        val ride = _rides[rideId] ?: throw IllegalStateException("Ride not found: $rideId")
        val rideStatus = sampleDriver.copy(
            rideId = rideId,
            status = status,
            agreedFare = ride.proposedFare,
        )
        statusFlowFor(rideId).value = rideStatus
        return rideStatus
    }

    override fun observeRideStatus(rideId: String): StateFlow<RideStatus> = statusFlowFor(rideId)

    override fun getDriverProfile(rideId: String): RideStatus =
        sampleDriver.copy(rideId = rideId, status = "REQUESTED")

    private fun statusFlowFor(rideId: String): MutableStateFlow<RideStatus> =
        _rideStatusFlows.getOrPut(rideId) { MutableStateFlow(defaultStatus(rideId)) }

    private fun defaultStatus(rideId: String): RideStatus = sampleDriver.copy(
        rideId = rideId,
        status = "PENDING",
        driverName = "",
        driverRating = 0f,
        vehicleInfo = "",
        agreedFare = 0.0,
    )

    private suspend fun simulateNetworkDelay() = delay(NETWORK_DELAY_MS.milliseconds)
}
