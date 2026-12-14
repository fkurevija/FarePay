package com.combustiblelemonlabs.farepay.domain.repository

import com.combustiblelemonlabs.farepay.domain.model.TransitRateEstimate

/**
 * Strategy interface for local transit and rideshare rate estimation providers.
 */
interface TransitRateProvider {
    val providerName: String

    /**
     * Retrieves a rate estimate for the given route.
     *
     * @param pickup pickup location address or coordinates
     * @param dropoff dropoff location address or coordinates
     * @return [TransitRateEstimate] if successful, or null if unavailable
     */
    suspend fun getRateEstimate(pickup: String, dropoff: String): TransitRateEstimate?
}
