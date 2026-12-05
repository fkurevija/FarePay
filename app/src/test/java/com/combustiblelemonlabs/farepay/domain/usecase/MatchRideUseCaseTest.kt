package com.combustiblelemonlabs.farepay.domain.usecase

import com.combustiblelemonlabs.farepay.domain.model.NegotiationState
import com.combustiblelemonlabs.farepay.domain.repository.NegotiationRepository
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Unit tests for [MatchRideUseCase].
 *
 * Verifies successful ride matching with a driver.
 */
class MatchRideUseCaseTest {

    @Test
    fun `match ride success`() = runTest {
        // Arrange
        val repository = mockNegotiationRepository(rideId = "ride_101")
        val useCase = MatchRideUseCase(repository)

        // Act
        val result = useCase("ride_101")

        // Assert
        assertEquals("ride_101", result.rideId)
        assertEquals("driver_001", result.driverId)
        assertEquals("MATCHED", result.status)
    }

    private fun mockNegotiationRepository(rideId: String): NegotiationRepository =
        object : NegotiationRepository {
            override suspend fun negotiateFare(negotiationState: NegotiationState): NegotiationState {
                throw UnsupportedOperationException()
            }

            override suspend fun matchRide(rideId: String): NegotiationState {
                val existing = NegotiationState(
                    rideId = rideId,
                    riderId = "rider_001",
                    driverId = "",
                    proposedFare = 0.0,
                    status = "PENDING"
                )
                return existing.copy(
                    status = "MATCHED",
                    driverId = "driver_001"
                )
            }

            override fun observeNegotiationState(rideId: String): kotlinx.coroutines.flow.StateFlow<NegotiationState> {
                throw UnsupportedOperationException()
            }
        }
}
