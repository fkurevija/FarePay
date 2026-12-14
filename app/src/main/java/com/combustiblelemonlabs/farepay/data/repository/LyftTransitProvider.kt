package com.combustiblelemonlabs.farepay.data.repository

import android.net.Uri
import com.combustiblelemonlabs.farepay.domain.model.TransitRateEstimate
import com.combustiblelemonlabs.farepay.domain.repository.TransitRateProvider
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

/**
 * Option A provider for Lyft cost estimates and deep-linking.
 */
@Singleton
open class LyftTransitProvider @Inject constructor() : TransitRateProvider {

    override val providerName: String = "Lyft"

    override suspend fun getRateEstimate(pickup: String, dropoff: String): TransitRateEstimate? {
        if (pickup.isBlank() || dropoff.isBlank()) return null

        val chars = max(pickup.length, dropoff.length).toDouble()
        val fare = 13.50 + (chars * 0.38)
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
