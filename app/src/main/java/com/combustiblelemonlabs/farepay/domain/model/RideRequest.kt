package com.combustiblelemonlabs.farepay.domain.model

import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import java.time.Instant

/**
 * Represents a ride request created by a rider.
 *
 * @param id unique identifier for the ride request
 * @param pickup pickup location address or coordinates
 * @param dropoff dropoff location address or coordinates
 * @param proposedFare the fare amount proposed by the rider
 * @param status current status of the ride request (e.g., "PENDING", "ACCEPTED", "REJECTED")
 * @param createdAt timestamp when the ride request was created
 * @param counterOfferedBy the role that submitted the latest counter-offer, if any
 * @param version optimistic concurrency version, incremented on each update
 * @param updatedAt timestamp when the ride request was last updated
 */
data class RideRequest(
    val id: String,
    val pickup: String,
    val dropoff: String,
    val proposedFare: Double,
    val status: String,
    val createdAt: Instant = Instant.now(),
    val counterOfferedBy: SessionRole? = null,
    val version: Int = 0,
    val updatedAt: Instant = Instant.now(),
)
