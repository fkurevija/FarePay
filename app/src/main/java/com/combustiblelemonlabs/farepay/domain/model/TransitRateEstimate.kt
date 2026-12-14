package com.combustiblelemonlabs.farepay.domain.model

/**
 * Represents a fare estimate from an external transit or rideshare provider (Uber, Lyft, Cab, or internal history).
 *
 * @param providerName name of the service provider (e.g. "Uber", "Lyft", "Taxi", "FarePay Historical")
 * @param estimatedFare estimated fare amount
 * @param minFare minimum estimated fare in range
 * @param maxFare maximum estimated fare in range
 * @param currency currency code (default USD)
 * @param deepLinkUri optional deep link URI to launch the external provider app
 * @param isEstimatedFallback true if rate was derived via Option C fallback (historical/heuristic estimate) due to external service unreachability
 */
data class TransitRateEstimate(
    val providerName: String,
    val estimatedFare: Double,
    val minFare: Double = estimatedFare,
    val maxFare: Double = estimatedFare,
    val currency: String = "USD",
    val deepLinkUri: String? = null,
    val isEstimatedFallback: Boolean = false,
)
