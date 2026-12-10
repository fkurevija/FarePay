package com.combustiblelemonlabs.farepay.data.repository

import android.util.Log
import com.combustiblelemonlabs.farepay.domain.model.NegotiationState
import com.combustiblelemonlabs.farepay.domain.repository.NegotiationRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

/**
 * Hilt-injected implementation of [NegotiationRepository].
 *
 * Simulates network calls using [kotlinx.coroutines.delay] and maintains an in-memory
 * cache of negotiation states.
 */
@Singleton
class FarePayNegotiationRepository @Inject constructor() : NegotiationRepository {

    private companion object {
        const val TAG = "FarePayNegotiationRepository"
        private const val NETWORK_DELAY_MS = 600L
    }

    private val _negotiationFlows = ConcurrentHashMap<String, MutableStateFlow<NegotiationState>>()

    override suspend fun negotiateFare(negotiationState: NegotiationState): NegotiationState {
        Log.d(TAG, "Negotiating fare for ride: ${negotiationState.rideId}")
        simulateNetworkDelay()
        stateFor(negotiationState.rideId).value = negotiationState
        return negotiationState
    }

    override suspend fun matchRide(rideId: String): NegotiationState {
            Log.d(TAG, "Matching ride: $rideId with a driver")
            simulateNetworkDelay()
            val existing = stateFor(rideId).value
            val base = if (existing.riderId.isEmpty()) existing.copy(riderId = "rider_001") else existing
            val matched = base.copy(status = "MATCHED", driverId = "driver_001")
            stateFor(rideId).value = matched
            return matched
        }

        override suspend fun clearNegotiations() {
            Log.d(TAG, "Clearing all negotiations")
            _negotiationFlows.keys.toList().forEach { rideId ->
                stateFor(rideId).value = NegotiationState(
                rideId = rideId,
                riderId = "",
                driverId = "",
                proposedFare = 0.0,
                status = "CANCELLED",
            )
            }
            _negotiationFlows.clear()
        }

        override suspend fun hasNegotiations(): Boolean {
            Log.d(TAG, "Checking negotiations: ${_negotiationFlows.size}")
            return _negotiationFlows.isNotEmpty()
        }

    override fun observeNegotiationState(rideId: String): StateFlow<NegotiationState> = stateFor(rideId)

    private fun stateFor(rideId: String): MutableStateFlow<NegotiationState> =
        _negotiationFlows.getOrPut(rideId) {
            MutableStateFlow(
                NegotiationState(
                    rideId = rideId,
                    riderId = "",
                    driverId = "",
                    proposedFare = 0.0,
                    status = "PENDING",
                )
            )
        }

    private suspend fun simulateNetworkDelay() = delay(NETWORK_DELAY_MS.milliseconds)
}
