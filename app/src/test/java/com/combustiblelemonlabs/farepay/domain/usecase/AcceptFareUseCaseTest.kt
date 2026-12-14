package com.combustiblelemonlabs.farepay.domain.usecase

import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.Test

/**
 * Unit tests for [AcceptFareUseCase].
 *
 * Verifies successful fare acceptance and error handling.
 */
class AcceptFareUseCaseTest {

    @Test
    fun `accept fare success`() = runTest {
        // Arrange
        val repository = mockRideRepository(existingRideId = "ride_789", shouldThrow = false)
        val useCase = AcceptFareUseCase(repository)
        val agreedFare = 18.00

        // Act
        val result = useCase("ride_789", agreedFare)

        // Assert
        assertEquals("ride_789", result.id)
        assertEquals("ACCEPTED", result.status)
        assertEquals(18.00, result.proposedFare)
    }

    @Test
    fun `accept fare throws when ride not found`() = runTest {
        // Arrange
        val repository = mockRideRepository(existingRideId = "ride_789", shouldThrow = true)
        val useCase = AcceptFareUseCase(repository)

        // Act & Assert
        try {
            useCase("nonexistent_ride", 25.00)
            fail("Expected IllegalStateException was not thrown")
        } catch (e: IllegalStateException) {
            assertEquals("Ride not found: nonexistent_ride", e.message)
        }
    }

    private fun mockRideRepository(existingRideId: String, shouldThrow: Boolean): RideRepository =
        object : RideRepository {
            override suspend fun createRideRequest(rideRequest: RideRequest): RideRequest {
                throw UnsupportedOperationException()
            }

            override suspend fun getRide(rideId: String): RideRequest? =
                if (rideId == existingRideId) RideRequest(
                    id = rideId,
                    pickup = "123 Main St",
                    dropoff = "456 Oak Ave",
                    proposedFare = 15.00,
                    status = "PENDING"
                ) else null

            override suspend fun acceptFare(rideId: String, agreedFare: Double): RideRequest {
                if (shouldThrow) throw IllegalStateException("Ride not found: $rideId")
                val ride = getRide(rideId) ?: throw IllegalStateException("Ride not found: $rideId")
                return ride.copy(status = "ACCEPTED", proposedFare = agreedFare)
            }

            override suspend fun updatePendingRideFare(rideId: String, newFare: Double): RideRequest {
                throw UnsupportedOperationException()
            }

            override suspend fun submitCounterOffer(rideId: String, counterOffer: Double, byRole: SessionRole): RideRequest {
                throw UnsupportedOperationException()
            }

            override suspend fun updateRideStatus(rideId: String, status: String): com.combustiblelemonlabs.farepay.domain.model.RideStatus {
                throw UnsupportedOperationException()
            }

            override fun observeRideStatus(rideId: String): kotlinx.coroutines.flow.StateFlow<com.combustiblelemonlabs.farepay.domain.model.RideStatus> {
                throw UnsupportedOperationException()
            }
        }
}
