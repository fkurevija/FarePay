package com.combustiblelemonlabs.farepay.domain.usecase

import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.fail
import org.junit.jupiter.api.Test

class UpdatePendingRideFareUseCaseTest {

    @Test
    fun `successfully updates fare for pending ride`() = runTest {
        val rideRepo = FakeRideRepository(
            initialRide = RideRequest(
                id = "r1",
                pickup = "Station",
                dropoff = "Mall",
                proposedFare = 15.0,
                status = "PENDING",
            )
        )
        val useCase = UpdatePendingRideFareUseCase(rideRepo)

        val updated = useCase("r1", 25.0)

        assertEquals(25.0, updated.proposedFare)
        assertEquals("PENDING", updated.status)
    }

    @Test
    fun `throws IllegalStateException when editing non-pending ride`() = runTest {
        val rideRepo = FakeRideRepository(
            initialRide = RideRequest(
                id = "r2",
                pickup = "Station",
                dropoff = "Mall",
                proposedFare = 15.0,
                status = "ACCEPTED",
            )
        )
        val useCase = UpdatePendingRideFareUseCase(rideRepo)

        try {
            useCase("r2", 25.0)
            fail("Expected IllegalStateException for ACCEPTED ride update")
        } catch (e: IllegalStateException) {
            assertEquals("Cannot edit fare for ACCEPTED ride", e.message)
        }
    }

    private class FakeRideRepository(var initialRide: RideRequest) : RideRepository {
        override suspend fun createRideRequest(rideRequest: RideRequest): RideRequest = rideRequest
        override suspend fun getRide(rideId: String): RideRequest? = if (initialRide.id == rideId) initialRide else null
        override suspend fun getRides(): List<RideRequest> = listOf(initialRide)
        override suspend fun acceptFare(rideId: String, agreedFare: Double): RideRequest = throw UnsupportedOperationException()
        override suspend fun updatePendingRideFare(rideId: String, newFare: Double): RideRequest {
            if (!initialRide.status.equals("PENDING", ignoreCase = true)) {
                throw IllegalStateException("Cannot edit fare for ${initialRide.status} ride")
            }
            initialRide = initialRide.copy(proposedFare = newFare)
            return initialRide
        }
        override suspend fun submitCounterOffer(rideId: String, counterOffer: Double, byRole: SessionRole): RideRequest = throw UnsupportedOperationException()
        override suspend fun updateRideStatus(rideId: String, status: String): com.combustiblelemonlabs.farepay.domain.model.RideStatus = throw UnsupportedOperationException()
        override fun observeRideStatus(rideId: String): StateFlow<com.combustiblelemonlabs.farepay.domain.model.RideStatus> = throw UnsupportedOperationException()
    }
}
