package com.combustiblelemonlabs.farepay.data.repository

import com.combustiblelemonlabs.farepay.domain.model.TransitRateEstimate
import com.combustiblelemonlabs.farepay.domain.repository.TransitRateProvider
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Option C fallback provider for municipal taxi / cab metered rate estimates using Firebase Remote Config and route distance.
 */
@Singleton
class TaxiMeteredProvider @Inject constructor(
    private val pricingConfigRepository: PricingConfigRepository,
    private val routeDistanceCalculator: RouteDistanceCalculator,
) : TransitRateProvider {

    override val providerName: String = "Local Cab (Estimated)"

    override suspend fun getRateEstimate(pickup: String, dropoff: String): TransitRateEstimate? {
        if (pickup.isBlank() || dropoff.isBlank()) return null

        val distanceMiles = routeDistanceCalculator.getRouteDistanceMiles(pickup, dropoff)
        val baseFare = pricingConfigRepository.getBaseFare()
        val perMileRate = pricingConfigRepository.getPerMileRate()
        val fare = baseFare + (distanceMiles * perMileRate)
        val minFare = fare * 0.9
        val maxFare = fare * 1.15

        return TransitRateEstimate(
            providerName = providerName,
            estimatedFare = fare,
            minFare = minFare,
            maxFare = maxFare,
            isEstimatedFallback = true,
        )
    }
}
