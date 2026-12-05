package com.combustiblelemonlabs.farepay.viewmodel

import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.RideStatus
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import com.combustiblelemonlabs.farepay.domain.usecase.CreateRideRequestUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Regression test: a ride created through the request flow must be given a real,
 * non-empty id that the repository can retrieve and that a later fare acceptance
 * can act on. Previously the ride was created with `id = ""` and the negotiation
 * path used a hardcoded "unknown_ride", so acceptance failed with "Ride not found".
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RideRequestViewModelTest {

    @Test
    fun `created ride has a non-empty id that is retrievable and accepted`() = runBlocking {
        // Real dispatchers + a fake in-memory repo (no network delay) so the flow completes
        // promptly; poll for the condition instead of assuming a fixed duration.
        Dispatchers.setMain(Dispatchers.Default)
        try {
            val repo = InMemoryRideRepository()
            val vm = RideRequestViewModel(CreateRideRequestUseCase(repo))
            vm.updatePickup("Pickup A")
            vm.updateDropoff("Dropoff B")
            vm.updateProposedFare("15.00")
            vm.postRideRequest()

            withTimeout(5_000) {
                while (vm.uiState.value.rideId.isEmpty()) delay(5)
            }

            val state = vm.uiState.value
            assertNull(state.error, "posting should not fail: ${state.error}")
            assertTrue(state.rideId.isNotEmpty(), "created ride id must not be empty")

            val created = repo.getRide(state.rideId)
            assertNotNull(created, "created ride must be stored under its id")
            assertEquals("Pickup A", created!!.pickup)

            // A later acceptance must target the real ride, not a sentinel.
            val accepted = repo.acceptFare(state.rideId, 18.0)
            assertEquals("ACCEPTED", accepted.status)
            assertEquals(18.0, accepted.proposedFare)
        } finally {
            Dispatchers.resetMain()
        }
    }

    private class InMemoryRideRepository : RideRepository {
        private val rides = mutableMapOf<String, RideRequest>()

        override suspend fun createRideRequest(rideRequest: RideRequest): RideRequest {
            rides[rideRequest.id] = rideRequest
            return rideRequest
        }

        override suspend fun getRide(rideId: String): RideRequest? = rides[rideId]

        override suspend fun acceptFare(rideId: String, agreedFare: Double): RideRequest {
            val ride = rides[rideId] ?: throw IllegalStateException("Ride not found: $rideId")
            return ride.copy(status = "ACCEPTED", proposedFare = agreedFare)
        }

        override suspend fun submitCounterOffer(rideId: String, counterOffer: Double): RideRequest {
            val ride = rides[rideId] ?: throw IllegalStateException("Ride not found: $rideId")
            return ride.copy(status = "COUNTER_OFFERED", proposedFare = counterOffer)
        }

        override suspend fun updateRideStatus(rideId: String, status: String): RideStatus {
            val ride = rides[rideId] ?: throw IllegalStateException("Ride not found: $rideId")
            return RideStatus(
                rideId = rideId,
                status = status,
                driverName = "Driver",
                driverRating = 4.8f,
                vehicleInfo = "Car",
                agreedFare = ride.proposedFare,
            )
        }

        override fun observeRideStatus(rideId: String): StateFlow<RideStatus> =
            throw UnsupportedOperationException("not used in this test")
    }
}
