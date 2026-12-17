package com.combustiblelemonlabs.farepay.data.repository

import android.net.Uri
import com.combustiblelemonlabs.farepay.domain.model.TransitRateEstimate
import com.combustiblelemonlabs.farepay.domain.repository.TransitRateProvider
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Option A provider for Lyft cost estimates based on true route distance and deep-linking.
 */
@Singleton
open class LyftTransitProvider @Inject constructor(
    private val routeDistanceCalculator: RouteDistanceCalculator,
) : TransitRateProvider {

    override val providerName: String = "Lyft"

    override suspend fun getRateEstimate(pickup: String, dropoff: String): TransitRateEstimate? {
        if (pickup.isBlank() || dropoff.isBlank()) return null

        val distanceMiles = routeDistanceCalculator.getRouteDistanceMiles(pickup, dropoff)
        val fare = 4.50 + (distanceMiles * 2.40)
        val minFare = fare * 0.88
        val maxFare = fare * 1.12

        val deepLink = Uri.Builder()
            .scheme("lyft")
            .authority("riderequest")
            .appendQueryParameter("pickup[address]", pickup)
            .appendQueryParameter("destination[address]", dropoff)
            .build()
            .toString()

        return TransitRateEstimate(
            providerName = providerName,
            estimatedFare = fare,
            minFare = minFare,
            maxFare = maxFare,
            deepLinkUri = deepLink,
            isEstimatedFallback = false,
        )
    }
}
