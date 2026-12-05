package com.combustiblelemonlabs.farepay.data.repository

import android.util.Log
import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.RideStatus
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/**
 * Hilt-injected implementation of [RideRepository].
 *
 * Simulates network calls using [kotlinx.coroutines.delay] and maintains an in-memory
 * cache of ride requests and their statuses.
 */
@Singleton
class FarePayRideRepository @Inject constructor(
    @ApplicationContext private val context: android.content.Context
) : RideRepository {

    private companion object {
        const val TAG = "FarePayRideRepository"
        private const val NETWORK_DELAY_MS = 800L
    }

    private val _rides = mutableMapOf<String, RideRequest>()
    private val _rideStatuses = mutableMapOf<String, RideStatus>()

    private val scope = CoroutineScope(Job() + Dispatchers.IO)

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

    override suspend fun acceptFare(rideId: String, agreedFare: Double): RideRequest {
        Log.d(TAG, "Accepting fare for ride: $rideId, agreedFare: $agreedFare")
        simulateNetworkDelay()
        val ride = _rides[rideId] ?: throw IllegalStateException("Ride not found: $rideId")
        val updated = ride.copy(status = "ACCEPTED")
        _rides[rideId] = updated
        return updated
    }

    override suspend fun submitCounterOffer(rideId: String, counterOffer: Double): RideRequest {
        Log.d(TAG, "Submitting counter-offer for ride: $rideId, counterOffer: $counterOffer")
        simulateNetworkDelay()
        val ride = _rides[rideId] ?: throw IllegalStateException("Ride not found: $rideId")
        val updated = ride.copy(status = "COUNTER_OFFERED", proposedFare = counterOffer)
        _rides[rideId] = updated
        return updated
    }

    override suspend fun updateRideStatus(rideId: String, status: String): RideStatus {
        Log.d(TAG, "Updating ride status: $rideId -> $status")
        simulateNetworkDelay()
        val ride = _rides[rideId] ?: throw IllegalStateException("Ride not found: $rideId")
        val rideStatus = RideStatus(
            rideId = rideId,
            status = status,
            driverName = "Driver Alex",
            driverRating = 4.8f,
            vehicleInfo = "Toyota Camry · ABC-1234",
            agreedFare = ride.proposedFare
        )
        _rideStatuses[rideId] = rideStatus
        return rideStatus
    }

    override fun observeRideStatus(rideId: String): StateFlow<RideStatus> {
        return MutableStateFlow(
            _rideStatuses[rideId] ?: RideStatus(
                rideId = rideId,
                status = "PENDING",
                driverName = "",
                driverRating = 0f,
                vehicleInfo = "",
                agreedFare = 0.0
            )
        ).stateIn(scope, SharingStarted.WhileSubscribed(5000), initialValue)
    }

    private suspend fun simulateNetworkDelay() = delay(NETWORK_DELAY_MS)

    private val initialValue: RideStatus
        get() = RideStatus(
            rideId = "",
            status = "PENDING",
            driverName = "",
            driverRating = 0f,
            vehicleInfo = "",
            agreedFare = 0.0
        )
}
