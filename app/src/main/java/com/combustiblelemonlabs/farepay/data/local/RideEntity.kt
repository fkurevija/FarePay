package com.combustiblelemonlabs.farepay.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import java.time.Instant

/**
 * Room entity for persisting ride requests locally (offline-first cache).
 *
 * Mirrors [com.combustiblelemonlabs.farepay.domain.model.RideRequest] but uses
 * primitive columns for Room compatibility.
 *
 * @param id unique identifier for the ride request (primary key)
 * @param pickup pickup location address or coordinates
 * @param dropoff dropoff location address or coordinates
 * @param proposedFare the fare amount proposed by the rider
 * @param status current status of the ride request
 * @param createdAt epoch milliseconds when the ride request was created
 * @param counterOfferedBy name of the role that submitted the latest counter-offer, if any
 * @param version optimistic concurrency version, incremented on each update
 * @param updatedAt epoch milliseconds when the ride request was last updated
 * @param idempotencyKey client-generated key to deduplicate rides on reconnect
 */
@Entity(tableName = "rides")
data class RideEntity(
    @PrimaryKey
    val id: String,
    val pickup: String,
    val dropoff: String,
    val proposedFare: Double,
    val status: String,
    val createdAt: Long,
    val counterOfferedBy: String?,
    val version: Int,
    val updatedAt: Long,
    val idempotencyKey: String?,
)

/** Converts a domain [RideRequest] to a [RideEntity]. */
fun RideEntity.toDomain(
    counterOfferedBy: SessionRole? = null,
): com.combustiblelemonlabs.farepay.domain.model.RideRequest =
    com.combustiblelemonlabs.farepay.domain.model.RideRequest(
        id = id,
        pickup = pickup,
        dropoff = dropoff,
        proposedFare = proposedFare,
        status = status,
        createdAt = java.time.Instant.ofEpochMilli(createdAt),
        counterOfferedBy = counterOfferedBy,
        version = version,
        updatedAt = java.time.Instant.ofEpochMilli(updatedAt),
    )

/** Converts a domain [RideRequest] to a [RideEntity]. */
fun com.combustiblelemonlabs.farepay.domain.model.RideRequest.toEntity(
    idempotencyKey: String? = null,
): RideEntity =
    RideEntity(
        id = id,
        pickup = pickup,
        dropoff = dropoff,
        proposedFare = proposedFare,
        status = status,
        createdAt = createdAt.toEpochMilli(),
        counterOfferedBy = counterOfferedBy?.name,
        version = version,
        updatedAt = updatedAt.toEpochMilli(),
        idempotencyKey = idempotencyKey,
    )
