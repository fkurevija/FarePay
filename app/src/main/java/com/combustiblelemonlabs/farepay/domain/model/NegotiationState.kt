package com.combustiblelemonlabs.farepay.domain.model

/**
 * Represents the current state of fare negotiation between a rider and a driver.
 *
 * @param rideId the ride this negotiation belongs to
 * @param riderId the rider participating in the negotiation
 * @param driverId the driver participating in the negotiation
 * @param proposedFare the fare amount currently on the table
 * @param counterOffer the latest counter-offer (null if none has been made yet)
 * @param status current negotiation status (e.g., "ONGOING", "AGREED", "CANCELLED")
 */
data class NegotiationState(
    val rideId: String,
    val riderId: String,
    val driverId: String,
    val proposedFare: Double,
    val counterOffer: Double? = null,
    val status: String = "ONGOING",
)
