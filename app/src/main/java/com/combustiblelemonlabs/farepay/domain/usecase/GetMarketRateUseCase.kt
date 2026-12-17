package com.combustiblelemonlabs.farepay.domain.usecase

import com.combustiblelemonlabs.farepay.data.repository.RouteDistanceCalculator
import com.combustiblelemonlabs.farepay.domain.model.MarketComparisonStatus
import com.combustiblelemonlabs.farepay.domain.model.MarketRateSummary
import com.combustiblelemonlabs.farepay.domain.repository.RideHistoryRepository
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject

/**
 * Use case for computing market rate statistics for a ride route or trip based on true distance.
 */
class GetMarketRateUseCase @Inject constructor(
    private val rideHistoryRepository: RideHistoryRepository,
    private val rideRepository: RideRepository,
    private val routeDistanceCalculator: RouteDistanceCalculator,
) {

    private companion object {
        private const val LOWER_BOUND_PERCENT = -15.0
        private const val UPPER_BOUND_PERCENT = 15.0
    }

    suspend operator fun invoke(
        pickup: String = "",
        dropoff: String = "",
        proposedFare: Double? = null,
    ): MarketRateSummary = withContext(Dispatchers.Default) {
        val distanceMiles = routeDistanceCalculator.getRouteDistanceMiles(pickup, dropoff)
        val distanceAdjustedAvg = maxOf(8.0, 4.00 + (distanceMiles * 2.75))
        val distanceAdjustedMin = distanceAdjustedAvg * 0.75
        val distanceAdjustedMax = distanceAdjustedAvg * 1.35

        val completedRides = rideHistoryRepository.getCompletedRides()
        val activeRides = try {
            rideRepository.getRides()
        } catch (_: Exception) {
            emptyList()
        }

        val completedFares = completedRides.map { it.agreedFare }
        val activeAcceptedFares = activeRides
            .filter { it.status.equals("ACCEPTED", ignoreCase = true) || it.status.equals("MATCHED", ignoreCase = true) }
            .map { it.proposedFare }

        val allFares = (completedFares + activeAcceptedFares).filter { it > 0.0 }

        val routeFares = if (pickup.isNotBlank() || dropoff.isNotBlank()) {
            val pickupLower = pickup.lowercase(Locale.ROOT).trim()
            val dropoffLower = dropoff.lowercase(Locale.ROOT).trim()

            val matchingHistoryFares = completedRides.filter { history ->
                val hPickup = history.pickup.lowercase(Locale.ROOT)
                val hDropoff = history.dropoff.lowercase(Locale.ROOT)
                (pickupLower.isNotBlank() && hPickup.contains(pickupLower)) ||
                    (dropoffLower.isNotBlank() && hDropoff.contains(dropoffLower))
            }.map { it.agreedFare }

            if (matchingHistoryFares.isNotEmpty()) matchingHistoryFares else allFares
        } else {
            allFares
        }

        if (routeFares.isEmpty()) {
            val status = computeComparisonStatus(proposedFare, distanceAdjustedAvg)
            val diff = computePercentageDifference(proposedFare, distanceAdjustedAvg)
            return@withContext MarketRateSummary(
                averageFare = distanceAdjustedAvg,
                medianFare = distanceAdjustedAvg,
                minFare = distanceAdjustedMin,
                maxFare = distanceAdjustedMax,
                sampleCount = 0,
                comparisonStatus = status,
                percentageDifference = diff,
            )
        }

        val count = routeFares.size
        val avg = routeFares.average()
        // Blend historical average with distance-based projection for robustness
        val blendedAvg = (avg * 0.6) + (distanceAdjustedAvg * 0.4)
        val sorted = routeFares.sorted()
        val min = minOf(sorted.first(), distanceAdjustedMin)
        val max = maxOf(sorted.last(), distanceAdjustedMax)
        val median = if (count % 2 == 1) {
            sorted[count / 2]
        } else {
            (sorted[count / 2 - 1] + sorted[count / 2]) / 2.0
        }

        val status = computeComparisonStatus(proposedFare, blendedAvg)
        val diff = computePercentageDifference(proposedFare, blendedAvg)

        MarketRateSummary(
            averageFare = blendedAvg,
            medianFare = median,
            minFare = min,
            maxFare = max,
            sampleCount = count,
            comparisonStatus = status,
            percentageDifference = diff,
        )
    }

    private fun computeComparisonStatus(proposedFare: Double?, avgFare: Double): MarketComparisonStatus {
        if (proposedFare == null || proposedFare <= 0.0) return MarketComparisonStatus.UNKNOWN
        val diff = computePercentageDifference(proposedFare, avgFare)
        return when {
            diff < LOWER_BOUND_PERCENT -> MarketComparisonStatus.UNDER_MARKET
            diff > UPPER_BOUND_PERCENT -> MarketComparisonStatus.ABOVE_MARKET
            else -> MarketComparisonStatus.FAIR_MARKET
        }
    }

    private fun computePercentageDifference(proposedFare: Double?, avgFare: Double): Double {
        if (proposedFare == null || proposedFare <= 0.0 || avgFare <= 0.0) return 0.0
        return ((proposedFare - avgFare) / avgFare) * 100.0
    }
}
