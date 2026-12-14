package com.combustiblelemonlabs.farepay.data.repository

import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.RideStatus
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Instant

/**
 * Unit tests for ride repository operations.
 *
 * Verifies ride creation, retrieval, and status observation using a mock repository.
 */
class RideRepositoryTest {

    @Test
    fun `create and retrieve ride success`() = runTest {
        // Arrange
        val repository = createMockRideRepository()
        val rideRequest = RideRequest(
            id = "ride_202",
            pickup = "Station A",
            dropoff = "Station B",
            proposedFare = 25.00,
            status = "PENDING",
            createdAt = Instant.now()
        )

        // Act
        val created = repository.createRideRequest(rideRequest)
        val retrieved = repository.getRide("ride_202")

        // Assert
        assertNotNull(created)
        assertEquals("ride_202", created.id)
        assertNotNull(retrieved)
        val r = checkNotNull(retrieved)
        assertEquals("ride_202", r.id)
        assertEquals("Station A", r.pickup)
        assertEquals(25.00, r.proposedFare)
    }

    @Test
    fun `get ride returns null when not found`() = runTest {
        // Arrange
        val repository = createMockRideRepository()

        // Act
        val result = repository.getRide("nonexistent_ride")

        // Assert
        assertNull(result)
    }

    @Test
    fun `observe ride status emits initial value`() = runTest {
        // Arrange
        val repository = createMockRideRepository()
        val rideId = "ride_303"

        // Act
        val statusFlow = repository.observeRideStatus(rideId)
        val initialStatus = statusFlow.first()

        // Assert
        assertNotNull(initialStatus)
        assertEquals(rideId, initialStatus.rideId)
        assertEquals("PENDING", initialStatus.status)
    }

    @Test
    fun `observe ride status updates after updateRideStatus`() = runTest {
        // Arrange
        val repository = createMockRideRepository()
        val rideId = "ride_404"
        repository.createRideRequest(
            RideRequest(
                id = rideId,
                pickup = "Airport",
                dropoff = "Hotel",
                proposedFare = 40.00,
                status = "PENDING"
            )
        )

        // Act
        val updatedStatus = repository.updateRideStatus(rideId, "DRIVER_ASSIGNED")
        val observedStatus = repository.observeRideStatus(rideId).first()

        // Assert
        assertEquals(rideId, updatedStatus.rideId)
        assertEquals("DRIVER_ASSIGNED", updatedStatus.status)
        assertEquals("DRIVER_ASSIGNED", observedStatus.status)
    }

    private fun createMockRideRepository(): RideRepository =
        object : RideRepository {
            private val rides = mutableMapOf<String, RideRequest>()
            private val statuses = mutableMapOf<String, RideStatus>()

            override suspend fun createRideRequest(rideRequest: RideRequest): RideRequest {
                rides[rideRequest.id] = rideRequest
                return rideRequest
            }

            override suspend fun getRide(rideId: String): RideRequest? = rides[rideId]

            override suspend fun acceptFare(rideId: String, agreedFare: Double): RideRequest {
                val ride = rides[rideId] ?: throw IllegalStateException("Ride not found: $rideId")
                return ride.copy(status = "ACCEPTED", proposedFare = agreedFare)
            }

            override suspend fun updatePendingRideFare(rideId: String, newFare: Double): RideRequest {
                val ride = rides[rideId] ?: throw IllegalStateException("Ride not found: $rideId")
                return ride.copy(proposedFare = newFare)
            }

            override suspend fun submitCounterOffer(rideId: String, counterOffer: Double, byRole: SessionRole): RideRequest {
                val ride = rides[rideId] ?: throw IllegalStateException("Ride not found: $rideId")
                return ride.copy(status = "COUNTER_OFFERED", proposedFare = counterOffer, counterOfferedBy = byRole)
            }

            override suspend fun updateRideStatus(rideId: String, status: String): RideStatus {
                val ride = rides[rideId] ?: throw IllegalStateException("Ride not found: $rideId")
                val rideStatus = RideStatus(
                    rideId = rideId,
                    status = status,
                    driverName = "Driver Alex",
                    driverRating = 4.8f,
                    vehicleInfo = "Toyota Camry · ABC-1234",
                    agreedFare = ride.proposedFare
                )
                statuses[rideId] = rideStatus
                return rideStatus
            }

            override fun observeRideStatus(rideId: String): kotlinx.coroutines.flow.StateFlow<RideStatus> {
                return kotlinx.coroutines.flow.MutableStateFlow(
                    statuses[rideId] ?: RideStatus(
                        rideId = rideId,
                        status = "PENDING",
                        driverName = "",
                        driverRating = 0f,
                        vehicleInfo = "",
                        agreedFare = 0.0
                    )
                )
            }
        }
}
