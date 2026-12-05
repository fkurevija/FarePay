package com.combustiblelemonlabs.farepay.data.repository

import android.util.Log
import com.combustiblelemonlabs.farepay.domain.model.NegotiationState
import com.combustiblelemonlabs.farepay.domain.repository.NegotiationRepository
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
 * Hilt-injected implementation of [NegotiationRepository].
 *
 * Simulates network calls using [kotlinx.coroutines.delay] and maintains an in-memory
 * cache of negotiation states.
 */
@Singleton
class FarePayNegotiationRepository @Inject constructor(
    @ApplicationContext private val context: android.content.Context
) : NegotiationRepository {

    private companion object {
        const val TAG = "FarePayNegotiationRepository"
        private const val NETWORK_DELAY_MS = 600L
    }

    private val _negotiations = mutableMapOf<String, NegotiationState>()

    private val scope = CoroutineScope(Job() + Dispatchers.IO)

    override suspend fun negotiateFare(negotiationState: NegotiationState): NegotiationState {
        Log.d(TAG, "Negotiating fare for ride: ${negotiationState.rideId}")
        simulateNetworkDelay()
        _negotiations[negotiationState.rideId] = negotiationState
        return negotiationState
    }

    override suspend fun matchRide(rideId: String): NegotiationState {
        Log.d(TAG, "Matching ride: $rideId with a driver")
        simulateNetworkDelay()
        val existing = _negotiations[rideId]
        val matched = existing?.copy(
            status = "MATCHED",
            driverId = "driver_001"
        ) ?: NegotiationState(
            rideId = rideId,
            riderId = "rider_001",
            driverId = "driver_001",
            proposedFare = 0.0,
            status = "MATCHED"
        )
        _negotiations[rideId] = matched
        return matched
    }

    override fun observeNegotiationState(rideId: String): StateFlow<NegotiationState> {
        return MutableStateFlow(
            _negotiations[rideId] ?: NegotiationState(
                rideId = rideId,
                riderId = "",
                driverId = "",
                proposedFare = 0.0,
                status = "PENDING"
            )
        ).stateIn(scope, SharingStarted.WhileSubscribed(5000), initialValue)
    }

    private suspend fun simulateNetworkDelay() = delay(NETWORK_DELAY_MS)

    private val initialValue: NegotiationState
        get() = NegotiationState(
            rideId = "",
            riderId = "",
            driverId = "",
            proposedFare = 0.0,
            status = "PENDING"
        )
}
