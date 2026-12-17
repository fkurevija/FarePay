package com.combustiblelemonlabs.farepay.viewmodel

import com.combustiblelemonlabs.farepay.data.repository.RouteDistanceCalculator
import com.combustiblelemonlabs.farepay.data.SessionStateHolder
import com.combustiblelemonlabs.farepay.data.repository.FarePayRideHistoryRepository
import com.combustiblelemonlabs.farepay.domain.model.NegotiationState
import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.domain.repository.NegotiationRepository
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import com.combustiblelemonlabs.farepay.domain.usecase.GetMarketRateUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.GetRideUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.UpdatePendingRideFareUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.UpdateRideStatusUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.milliseconds
import com.combustiblelemonlabs.farepay.domain.model.RideStatus as DomainRideStatus

@OptIn(ExperimentalCoroutinesApi::class)
class RideStatusViewModelTest {

    private val routeDistanceCalculator = RouteDistanceCalculator()

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initializeRide maps persisted status and driver details`() = runBlocking {
            val repository = FakeRideRepository()
            repository.rides["ride_1"] = RideRequest(
                id = "ride_1",
                pickup = "123 Main St",
                dropoff = "456 Oak Ave",
                proposedFare = 18.5,
                status = "IN_PROGRESS",
            )
            val historyRepository = FarePayRideHistoryRepository()
            val negRepo = FakeNegotiationRepository()
            val viewModel = RideStatusViewModel(
                SessionStateHolder(repository, negRepo),
                UpdateRideStatusUseCase(repository),
                GetRideUseCase(repository),
                UpdatePendingRideFareUseCase(repository),
                GetMarketRateUseCase(historyRepository, repository, routeDistanceCalculator),
                repository,
                historyRepository,
            )

            viewModel.initializeRide("ride_1", "old pickup", "old dropoff", "0.00")
            delay(300.milliseconds)

            val state = viewModel.uiState.value
            assertEquals(RideStatus.InProgress, state.currentStatus)
            assertEquals("123 Main St", state.pickup)
            assertEquals("456 Oak Ave", state.dropoff)
            assertEquals("18.50", state.agreedFare)
            assertEquals("Driver Alex", state.driverName)
            assertEquals(4.8f, state.driverRating)
            assertEquals("Toyota Camry · ABC-1234", state.vehicleInfo)
    }

    @Test
    fun `acceptRide persists accepted status`() = runBlocking {
        try {
            val repository = FakeRideRepository()
            repository.rides["ride_2"] = RideRequest(
                id = "ride_2",
                pickup = "A",
                dropoff = "B",
                proposedFare = 12.0,
                status = "PENDING",
            )
            val historyRepo = FarePayRideHistoryRepository()
            val viewModel = RideStatusViewModel(
                SessionStateHolder(repository, FakeNegotiationRepository()),
                UpdateRideStatusUseCase(repository),
                GetRideUseCase(repository),
                UpdatePendingRideFareUseCase(repository),
                GetMarketRateUseCase(historyRepo, repository, routeDistanceCalculator),
                repository,
                historyRepo,
            )

            viewModel.initializeRide("ride_2", "A", "B", "12.00")
            delay(300.milliseconds)
            assertEquals(RideStatus.Requested, viewModel.uiState.value.currentStatus)

            viewModel.acceptRide()
            delay(300.milliseconds)

            assertEquals(RideStatus.Accepted, viewModel.uiState.value.currentStatus)
            assertEquals("ACCEPTED", repository.rides.getValue("ride_2").status)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `completeRide records the completed ride in history`() = runBlocking {
        try {
            val repository = FakeRideRepository()
            repository.rides["ride_3"] = RideRequest(
                id = "ride_3",
                pickup = "123 Main St",
                dropoff = "456 Oak Ave",
                proposedFare = 22.0,
                status = "IN_PROGRESS",
            )
            val historyRepository = FarePayRideHistoryRepository()
            val negRepo = FakeNegotiationRepository()
            val viewModel = RideStatusViewModel(
                SessionStateHolder(repository, negRepo),
                UpdateRideStatusUseCase(repository),
                GetRideUseCase(repository),
                UpdatePendingRideFareUseCase(repository),
                GetMarketRateUseCase(historyRepository, repository, routeDistanceCalculator),
                repository,
                historyRepository,
            )

            viewModel.initializeRide("ride_3", "123 Main St", "456 Oak Ave", "22.00")
            delay(300.milliseconds)
            viewModel.completeRide()
            delay(300.milliseconds)

            assertEquals(RideStatus.Completed, viewModel.uiState.value.currentStatus)
            assertEquals("COMPLETED", repository.rides.getValue("ride_3").status)
            val history = historyRepository.getCompletedRides()
            assertEquals(1, history.size)
            assertEquals("ride_3", history[0].rideId)
            assertEquals(22.0, history[0].agreedFare, 0.001)
            assertEquals("Driver Alex", history[0].driverName)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `initializeRide keeps requested when ride is missing`() = runBlocking {
        try {
            val repository = FakeRideRepository()
            val historyRepo = FarePayRideHistoryRepository()
            val viewModel = RideStatusViewModel(
                SessionStateHolder(repository, FakeNegotiationRepository()),
                UpdateRideStatusUseCase(repository),
                GetRideUseCase(repository),
                UpdatePendingRideFareUseCase(repository),
                GetMarketRateUseCase(historyRepo, repository, routeDistanceCalculator),
                repository,
                historyRepo,
            )

            viewModel.initializeRide("missing", "A", "B", "10.00")
            delay(300.milliseconds)

            assertEquals(RideStatus.Requested, viewModel.uiState.value.currentStatus)
            assertNotNull(viewModel.uiState.value.rideId)
            assertTrue(viewModel.uiState.value.pickup == "A")
        } finally {
            Dispatchers.resetMain()
        }
    }

    private class FakeRideRepository : RideRepository {
        val rides = mutableMapOf<String, RideRequest>()
        private val statuses = mutableMapOf<String, DomainRideStatus>()
        private val statusFlows = mutableMapOf<String, MutableStateFlow<DomainRideStatus>>()

        override suspend fun createRideRequest(rideRequest: RideRequest): RideRequest {
            rides[rideRequest.id] = rideRequest
            return rideRequest
        }

        override suspend fun getRide(rideId: String): RideRequest? = rides[rideId]

        override suspend fun getRides(): List<RideRequest> = rides.values.toList()

        override suspend fun clearRides() = Unit

        override suspend fun acceptFare(rideId: String, agreedFare: Double): RideRequest {
            val ride = rides.getValue(rideId)
            return ride.copy(status = "ACCEPTED", proposedFare = agreedFare)
        }

        override suspend fun updatePendingRideFare(rideId: String, newFare: Double): RideRequest {
            val ride = rides.getValue(rideId)
            val updated = ride.copy(proposedFare = newFare)
            rides[rideId] = updated
            return updated
        }

        override suspend fun submitCounterOffer(rideId: String, counterOffer: Double, byRole: SessionRole): RideRequest {
            val ride = rides.getValue(rideId)
            return ride.copy(status = "COUNTER_OFFERED", proposedFare = counterOffer, counterOfferedBy = byRole)
        }

        override suspend fun updateRideStatus(rideId: String, status: String): DomainRideStatus {
            val ride = rides.getValue(rideId)
            rides[rideId] = ride.copy(status = status)
            val rideStatus = DomainRideStatus(
                rideId = rideId,
                status = status,
                driverName = "Driver Alex",
                driverRating = 4.8f,
                vehicleInfo = "Toyota Camry · ABC-1234",
                agreedFare = ride.proposedFare,
            )
            statuses[rideId] = rideStatus
            statusFlowFor(rideId).value = rideStatus
            return rideStatus
        }

        override fun observeRideStatus(rideId: String): StateFlow<DomainRideStatus> = statusFlowFor(rideId)

        override fun getDriverProfile(rideId: String): DomainRideStatus = DomainRideStatus(
            rideId = rideId,
            status = statuses[rideId]?.status ?: "REQUESTED",
            driverName = "Driver Alex",
            driverRating = 4.8f,
            vehicleInfo = "Toyota Camry · ABC-1234",
            agreedFare = rides[rideId]?.proposedFare ?: 0.0,
        )

        private fun statusFlowFor(rideId: String): MutableStateFlow<DomainRideStatus> =
            statusFlows.getOrPut(rideId) {
                MutableStateFlow(
                    DomainRideStatus(
                        rideId = rideId,
                        status = statuses[rideId]?.status ?: "PENDING",
                        driverName = "",
                        driverRating = 0f,
                        vehicleInfo = "",
                        agreedFare = 0.0,
                    )
                )
            }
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
