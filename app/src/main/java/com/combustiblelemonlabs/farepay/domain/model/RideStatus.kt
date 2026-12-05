package com.combustiblelemonlabs.farepay.domain.model

/**
 * Represents the current status of an active ride.
 *
 * @param rideId the ride this status belongs to
 * @param status current ride status (e.g., "DRIVER_ASSIGNED", "ARRIVED", "IN_PROGRESS", "COMPLETED")
 * @param driverName name of the assigned driver
 * @param driverRating driver's rating (0.0 to 5.0)
 * @param vehicleInfo description of the driver's vehicle
 * @param agreedFare the final agreed-upon fare amount
 */
data class RideStatus(
    val rideId: String,
    val status: String,
    val driverName: String,
    val driverRating: Float,
    val vehicleInfo: String,
    val agreedFare: Double
)
