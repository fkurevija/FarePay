package com.combustiblelemonlabs.farepay.domain.repository

import com.combustiblelemonlabs.farepay.domain.model.NegotiationState
import kotlinx.coroutines.flow.StateFlow

/**
 * Repository interface for fare negotiation operations.
 *
 * Provides methods to negotiate fares and match riders with drivers.
 */
interface NegotiationRepository {

    /**
     * Negotiates a fare between a rider and a driver.
     *
     * @param negotiationState the initial negotiation state
     * @return the updated [NegotiationState] after negotiation
     */
    suspend fun negotiateFare(negotiationState: NegotiationState): NegotiationState

    /**
     * Matches a ride request with an available driver.
     *
     * @param rideId the ID of the ride to match
     * @return the matched [NegotiationState] with driver assignment
     */
    suspend fun matchRide(rideId: String): NegotiationState

    /**
         * Clears all negotiation states.
         *
         * Fakes may omit this; the production implementation overrides it.
         */
        suspend fun clearNegotiations() = Unit

    /**
     * Returns true if any negotiation state exists.
     *
     * Fakes may omit this; the production implementation overrides it.
     */
    suspend fun hasNegotiations(): Boolean = false

    /**
     * Observes the negotiation state for a given ride.
     *
     * @param rideId the ID of the ride to observe
     * @return a [StateFlow] emitting [NegotiationState] updates
     */
    fun observeNegotiationState(rideId: String): StateFlow<NegotiationState>
}
