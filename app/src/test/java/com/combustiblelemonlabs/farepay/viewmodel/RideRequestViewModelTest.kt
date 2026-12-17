package com.combustiblelemonlabs.farepay.viewmodel

import com.combustiblelemonlabs.farepay.data.repository.RouteDistanceCalculator
import com.combustiblelemonlabs.farepay.data.SessionStateHolder
import com.combustiblelemonlabs.farepay.data.repository.FarePayRideHistoryRepository
import com.combustiblelemonlabs.farepay.data.repository.InternalHistoryProvider
import com.combustiblelemonlabs.farepay.data.repository.LyftTransitProvider
import com.combustiblelemonlabs.farepay.data.repository.PricingConfigRepository
import com.combustiblelemonlabs.farepay.data.repository.TaxiMeteredProvider
import com.combustiblelemonlabs.farepay.data.repository.TransitRateAggregatorRepository
import com.combustiblelemonlabs.farepay.data.repository.UberTransitProvider
import com.combustiblelemonlabs.farepay.domain.model.NegotiationState
import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.RideStatus
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.domain.repository.LocationAutocompleteRepository
import com.combustiblelemonlabs.farepay.domain.repository.NegotiationRepository
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import com.combustiblelemonlabs.farepay.domain.usecase.CreateRideRequestUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.GetLocationAutocompleteUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.GetMarketRateUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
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

@OptIn(ExperimentalCoroutinesApi::class)
class RideRequestViewModelTest {

    private val routeDistanceCalculator = RouteDistanceCalculator()

    @Test
    fun `created ride has a non-empty id that is retrievable and accepted`() = runBlocking {
        Dispatchers.setMain(Dispatchers.Default)
        try {
            val repo = InMemoryRideRepository()
            val historyRepo = FarePayRideHistoryRepository()
            val negRepo = FakeNegotiationRepository()
            val getMarketRate = GetMarketRateUseCase(historyRepo, repo, routeDistanceCalculator)
            val aggregatorRepo = TransitRateAggregatorRepository(
                UberTransitProvider(routeDistanceCalculator),
                LyftTransitProvider(routeDistanceCalculator),
                TaxiMeteredProvider(PricingConfigRepository(), routeDistanceCalculator),
                InternalHistoryProvider(getMarketRate),
            )
            val vm = RideRequestViewModel(
                SessionStateHolder(repo, negRepo),
                CreateRideRequestUseCase(repo),
                getMarketRate,
                aggregatorRepo,
            )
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

            val accepted = repo.acceptFare(state.rideId, 18.0)
            assertEquals("ACCEPTED", accepted.status)
            assertEquals(18.0, accepted.proposedFare)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `updatePickup fetches location suggestions after debounce`() = runBlocking {
        Dispatchers.setMain(Dispatchers.Default)
        try {
            val autocompleteRepo = FakeLocationAutocompleteRepository()
            val useCase = GetLocationAutocompleteUseCase(autocompleteRepo)
            val repo = InMemoryRideRepository()
            val historyRepo = FarePayRideHistoryRepository()
            val getMarketRate = GetMarketRateUseCase(historyRepo, repo, routeDistanceCalculator)
            val aggregatorRepo = TransitRateAggregatorRepository(
                UberTransitProvider(routeDistanceCalculator),
                LyftTransitProvider(routeDistanceCalculator),
                TaxiMeteredProvider(PricingConfigRepository(), routeDistanceCalculator),
                InternalHistoryProvider(getMarketRate),
            )
            val vm = RideRequestViewModel(
                sessionStateHolder = SessionStateHolder(repo, FakeNegotiationRepository()),
                createRideRequestUseCase = CreateRideRequestUseCase(repo),
                getMarketRateUseCase = getMarketRate,
                transitAggregatorRepository = aggregatorRepo,
                getLocationAutocompleteUseCase = useCase,
            )

            vm.updatePickup("Main St")

            withTimeout(5_000) {
                while (vm.uiState.value.pickupSuggestions.isEmpty()) delay(10)
            }

            val suggestions = vm.uiState.value.pickupSuggestions
            assertEquals(2, suggestions.size)
            assertEquals("Main St Result 1", suggestions[0])

            vm.selectPickupSuggestion(suggestions[0])
            assertEquals("Main St Result 1", vm.uiState.value.pickup)
            assertTrue(vm.uiState.value.pickupSuggestions.isEmpty())
        } finally {
            Dispatchers.resetMain()
        }
    }

    private class FakeLocationAutocompleteRepository : LocationAutocompleteRepository {
        override suspend fun searchLocations(query: String): List<String> {
            return listOf("$query Result 1", "$query Result 2")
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

        override suspend fun updatePendingRideFare(rideId: String, newFare: Double): RideRequest {
            val ride = rides[rideId] ?: throw IllegalStateException("Ride not found: $rideId")
            val updated = ride.copy(proposedFare = newFare)
            rides[rideId] = updated
            return updated
        }

        override suspend fun submitCounterOffer(rideId: String, counterOffer: Double, byRole: SessionRole): RideRequest {
            val ride = rides[rideId] ?: throw IllegalStateException("Ride not found: $rideId")
            return ride.copy(status = "COUNTER_OFFERED", proposedFare = counterOffer, counterOfferedBy = byRole)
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

    private class FakeNegotiationRepository : NegotiationRepository {
        override suspend fun negotiateFare(negotiationState: NegotiationState): NegotiationState =
            negotiationState

        override suspend fun matchRide(rideId: String): NegotiationState =
            NegotiationState(
                rideId = rideId,
                riderId = "rider",
                driverId = "driver",
                proposedFare = 15.0,
                status = "MATCHED",
            )

        override fun observeNegotiationState(rideId: String): StateFlow<NegotiationState> =
            MutableStateFlow(
                NegotiationState(
                    rideId = rideId,
                    riderId = "rider",
                    driverId = "driver",
                    proposedFare = 0.0,
                    status = "PENDING",
                )
            )
    }
}
