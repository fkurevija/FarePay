package com.combustiblelemonlabs.farepay.domain.usecase

import com.combustiblelemonlabs.farepay.domain.model.MarketComparisonStatus
import com.combustiblelemonlabs.farepay.domain.model.MarketRateSummary
import com.combustiblelemonlabs.farepay.domain.repository.RideHistoryRepository
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import javax.inject.Inject

/**
 * Use case for computing market rate statistics for a ride route or trip.
 *
 * Analyzes historical completed rides and active accepted rides to compute
 * market average, median, min, max, and evaluates proposed fares against market norms.
 */
class GetMarketRateUseCase @Inject constructor(
    private val rideHistoryRepository: RideHistoryRepository,
    private val rideRepository: RideRepository,
) {

    private companion object {
        private const val DEFAULT_AVG_FARE = 18.50
        private const val DEFAULT_MIN_FARE = 12.00
        private const val DEFAULT_MAX_FARE = 25.00
        private const val LOWER_BOUND_PERCENT = -15.0
        private const val UPPER_BOUND_PERCENT = 15.0
    }

    /**
     * Computes market rate metrics for a given route and proposed fare.
     *
     * @param pickup pickup location
     * @param dropoff dropoff location
     * @param proposedFare optional proposed fare to evaluate against market rate
     * @return [MarketRateSummary] containing rate stats and comparison status
     */
    suspend operator fun invoke(
        pickup: String = "",
        dropoff: String = "",
        proposedFare: Double? = null,
    ): MarketRateSummary = withContext(Dispatchers.Default) {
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
            val status = computeComparisonStatus(proposedFare, DEFAULT_AVG_FARE)
            val diff = computePercentageDifference(proposedFare, DEFAULT_AVG_FARE)
            return@withContext MarketRateSummary(
                averageFare = DEFAULT_AVG_FARE,
                medianFare = DEFAULT_AVG_FARE,
                minFare = DEFAULT_MIN_FARE,
                maxFare = DEFAULT_MAX_FARE,
                sampleCount = 0,
                comparisonStatus = status,
                percentageDifference = diff,
            )
        }

        val count = routeFares.size
        val avg = routeFares.average()
        val sorted = routeFares.sorted()
        val min = sorted.first()
        val max = sorted.last()
        val median = if (count % 2 == 1) {
            sorted[count / 2]
        } else {
            (sorted[count / 2 - 1] + sorted[count / 2]) / 2.0
        }

        val status = computeComparisonStatus(proposedFare, avg)
        val diff = computePercentageDifference(proposedFare, avg)

        MarketRateSummary(
            averageFare = avg,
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
