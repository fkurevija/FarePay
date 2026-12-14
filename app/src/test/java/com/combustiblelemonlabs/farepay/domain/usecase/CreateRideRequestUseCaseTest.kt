package com.combustiblelemonlabs.farepay.domain.usecase

import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.Test
import java.time.Instant

/**
 * Unit tests for [CreateRideRequestUseCase].
 *
 * Verifies successful ride request creation and error handling.
 */
class CreateRideRequestUseCaseTest {

    @Test
    fun `create ride request success`() = runTest {
        // Arrange
        val repository = mockRideRepository(shouldThrow = false)
        val useCase = CreateRideRequestUseCase(repository)
        val rideRequest = RideRequest(
            id = "ride_123",
            pickup = "123 Main St",
            dropoff = "456 Oak Ave",
            proposedFare = 15.50,
            status = "PENDING",
            createdAt = Instant.now()
        )

        // Act
        val result = useCase(rideRequest)

        // Assert
        assertEquals(rideRequest.id, result.id)
        assertEquals(rideRequest.pickup, result.pickup)
        assertEquals(rideRequest.dropoff, result.dropoff)
        assertEquals(rideRequest.proposedFare, result.proposedFare)
        assertEquals("PENDING", result.status)
    }

    @Test
    fun `create ride request throws when repository fails`() = runTest {
        // Arrange
        val repository = mockRideRepository(shouldThrow = true)
        val useCase = CreateRideRequestUseCase(repository)
        val rideRequest = RideRequest(
            id = "ride_456",
            pickup = "789 Pine Rd",
            dropoff = "321 Elm St",
            proposedFare = 20.00,
            status = "PENDING"
        )

        // Act & Assert
        try {
            useCase(rideRequest)
            fail("Expected RuntimeException was not thrown")
        } catch (e: RuntimeException) {
            assertEquals("Database error", e.message)
        }
    }

    private fun mockRideRepository(shouldThrow: Boolean): RideRepository =
        object : RideRepository {
            override suspend fun createRideRequest(rideRequest: RideRequest): RideRequest {
                if (shouldThrow) throw RuntimeException("Database error")
                return rideRequest
            }

            override suspend fun getRide(rideId: String): RideRequest? = null

            override suspend fun acceptFare(rideId: String, agreedFare: Double): RideRequest {
                throw UnsupportedOperationException()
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
