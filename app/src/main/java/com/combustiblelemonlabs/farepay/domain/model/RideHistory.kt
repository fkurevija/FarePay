package com.combustiblelemonlabs.farepay.domain.model

import java.time.Instant

/**
 * Represents a completed ride entry in the ride history log.
 *
 * @param rideId unique identifier for the ride
 * @param pickup pickup location address
 * @param dropoff dropoff location address
 * @param agreedFare the final agreed-upon fare amount
 * @param status the final ride status (e.g., "COMPLETED")
 * @param completedAt timestamp when the ride was completed
 * @param driverName name of the driver who completed the ride
 * @param driverRating the driver's rating (0.0 to 5.0)
 */
data class RideHistory(
    val rideId: String,
    val pickup: String,
    val dropoff: String,
    val agreedFare: Double,
    val status: String,
    val completedAt: Instant,
    val driverName: String,
    val driverRating: Float,
)
