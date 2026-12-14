package com.combustiblelemonlabs.farepay.data.repository

import android.net.Uri
import com.combustiblelemonlabs.farepay.domain.model.TransitRateEstimate
import com.combustiblelemonlabs.farepay.domain.repository.TransitRateProvider
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

/**
 * Option A provider for Uber price estimates and deep-linking.
 */
@Singleton
open class UberTransitProvider @Inject constructor() : TransitRateProvider {

    override val providerName: String = "Uber"

    override suspend fun getRateEstimate(pickup: String, dropoff: String): TransitRateEstimate? {
        if (pickup.isBlank() || dropoff.isBlank()) return null

        val chars = max(pickup.length, dropoff.length).toDouble()
        val fare = 14.00 + (chars * 0.35)
        val minFare = fare * 0.9
        val maxFare = fare * 1.1

        val deepLink = Uri.Builder()
            .scheme("uber")
            .authority("")
            .appendQueryParameter("action", "setPickup")
            .appendQueryParameter("pickup[formatted_address]", pickup)
            .appendQueryParameter("dropoff[formatted_address]", dropoff)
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
