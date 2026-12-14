package com.combustiblelemonlabs.farepay.domain.model

/**
 * Visual indicator comparing a proposed fare against market historical stats.
 */
enum class MarketComparisonStatus {
    UNDER_MARKET,
    FAIR_MARKET,
    ABOVE_MARKET,
    UNKNOWN,
}

/**
 * Domain model representing market rate statistics for a trip or route.
 *
 * @param averageFare the historical average accepted fare for similar rides
 * @param medianFare the median accepted fare for similar rides
 * @param minFare the minimum recorded fare for similar rides
 * @param maxFare the maximum recorded fare for similar rides
 * @param sampleCount total number of historical data points used for calculation
 * @param comparisonStatus comparison status of a given proposed fare relative to the market
 * @param percentageDifference percentage difference of proposed fare compared to market average (e.g. -15.0 = 15% below average)
 */
data class MarketRateSummary(
    val averageFare: Double,
    val medianFare: Double = averageFare,
    val minFare: Double = averageFare,
    val maxFare: Double = averageFare,
    val sampleCount: Int = 0,
    val comparisonStatus: MarketComparisonStatus = MarketComparisonStatus.UNKNOWN,
    val percentageDifference: Double = 0.0,
)
