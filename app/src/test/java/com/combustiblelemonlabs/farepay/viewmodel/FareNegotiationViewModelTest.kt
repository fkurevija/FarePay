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
import com.combustiblelemonlabs.farepay.domain.repository.NegotiationRepository
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import com.combustiblelemonlabs.farepay.domain.usecase.AcceptFareUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.GetMarketRateUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.MatchRideUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.SubmitCounterOfferUseCase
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
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class FareNegotiationViewModelTest {

    private val routeDistanceCalculator = RouteDistanceCalculator()

    private lateinit var rideRepository: FakeRideRepository
    private lateinit var negotiationRepository: FakeNegotiationRepository
    private lateinit var sessionStateHolder: SessionStateHolder
    private lateinit var viewModel: FareNegotiationViewModel

    @BeforeEach
    fun setUp() {
        Dispatchers.setMain(Dispatchers.Default)
        rideRepository = FakeRideRepository()
        negotiationRepository = FakeNegotiationRepository()
        sessionStateHolder = SessionStateHolder(rideRepository, negotiationRepository)
        val historyRepo = FarePayRideHistoryRepository()
        val getMarketRateUseCase = GetMarketRateUseCase(historyRepo, rideRepository, routeDistanceCalculator)
        val aggregatorRepo = TransitRateAggregatorRepository(
            UberTransitProvider(routeDistanceCalculator),
            LyftTransitProvider(routeDistanceCalculator),
            TaxiMeteredProvider(PricingConfigRepository(), routeDistanceCalculator),
            InternalHistoryProvider(getMarketRateUseCase),
        )
        viewModel = FareNegotiationViewModel(
            sessionStateHolder,
            AcceptFareUseCase(rideRepository),
            SubmitCounterOfferUseCase(rideRepository),
            MatchRideUseCase(negotiationRepository),
            rideRepository,
            getMarketRateUseCase,
            aggregatorRepo,
        )
    }

    @AfterEach
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `adjustCounterOffer adds delta to proposed fare when counterOffer is empty`() {
        loadRide(SessionRole.RIDER, fare = 10.0)

        viewModel.adjustCounterOffer(2.0)
        assertEquals("12.00", viewModel.uiState.value.counterOffer)

        viewModel.adjustCounterOffer(-5.0)
        assertEquals("7.00", viewModel.uiState.value.counterOffer)
    }

    @Test
    fun `adjustCounterOfferPercent adjusts by percentage`() {
        loadRide(SessionRole.RIDER, fare = 20.0)

        viewModel.adjustCounterOfferPercent(10)
        assertEquals("22.00", viewModel.uiState.value.counterOffer)

        viewModel.adjustCounterOfferPercent(-10)
        assertEquals("19.80", viewModel.uiState.value.counterOffer)
    }

    @Test
    fun `acceptFare updates negotiation status and agrees on fare`() {
        loadRide(SessionRole.DRIVER, fare = 15.0)

        viewModel.acceptFare()
        runBlocking { delay(200) }

        val state = viewModel.uiState.value
        assertEquals(NegotiationStatus.Matched, state.negotiationStatus)
        assertEquals(15.0, rideRepository.acceptedFare)
    }

    @Test
    fun `submitCounterOffer updates ride proposal and role state`() {
        loadRide(SessionRole.DRIVER, fare = 15.0)
        viewModel.updateCounterOffer("18.00")

        viewModel.submitCounterOffer()
        runBlocking { delay(200) }

        val state = viewModel.uiState.value
        assertEquals("18.00", state.proposedFare)
        assertEquals(SessionRole.DRIVER, state.counterOfferedBy)
        assertEquals(NegotiationStatus.Pending, state.negotiationStatus)
    }

    @Test
    fun `driver can negotiate when status is PENDING`() {
        loadRide(SessionRole.DRIVER, fare = 15.0, status = "PENDING")
        assertTrue(viewModel.uiState.value.canNegotiate)
    }

    @Test
    fun `rider cannot negotiate when status is PENDING`() {
        loadRide(SessionRole.RIDER, fare = 15.0, status = "PENDING")
        assertFalse(viewModel.uiState.value.canNegotiate)
    }

    @Test
    fun `driver cannot negotiate their own counter offer`() {
        loadRide(SessionRole.DRIVER, fare = 18.0, status = "COUNTER_OFFERED", counterOfferedBy = SessionRole.DRIVER)
        assertFalse(viewModel.uiState.value.canNegotiate)
    }

    @Test
    fun `rider can negotiate driver counter offer`() {
        loadRide(SessionRole.RIDER, fare = 18.0, status = "COUNTER_OFFERED", counterOfferedBy = SessionRole.DRIVER)
        assertTrue(viewModel.uiState.value.canNegotiate)
    }

    private fun loadRide(
        role: SessionRole,
        fare: Double,
        status: String = "PENDING",
        counterOfferedBy: SessionRole? = null,
    ) {
        sessionStateHolder.setRole(role)
        rideRepository.rides["ride_1"] = RideRequest(
            id = "ride_1",
            pickup = "A",
            dropoff = "B",
            proposedFare = fare,
            status = status,
            counterOfferedBy = counterOfferedBy,
        )
        viewModel.updateRideDetails("ride_1", "A", "B", "%.2f".format(Locale.US, fare))
        runBlocking { delay(200) }
    }

    private class FakeRideRepository : RideRepository {
        val rides = mutableMapOf<String, RideRequest>()
        var acceptedFare: Double = 0.0

        init {
            rides["ride_1"] = RideRequest(
                id = "ride_1",
                pickup = "A",
                dropoff = "B",
                proposedFare = 20.0,
                status = "PENDING",
            )
        }

        override suspend fun createRideRequest(rideRequest: RideRequest): RideRequest {
            rides[rideRequest.id] = rideRequest
            return rideRequest
        }

        override suspend fun getRide(rideId: String): RideRequest? = rides[rideId]

        override suspend fun getRides(): List<RideRequest> = rides.values.toList()

        override suspend fun acceptFare(rideId: String, agreedFare: Double): RideRequest {
            acceptedFare = agreedFare
            val updated = rides.getValue(rideId).copy(
                status = "ACCEPTED",
                proposedFare = agreedFare,
            )
            rides[rideId] = updated
            return updated
        }

        override suspend fun updatePendingRideFare(rideId: String, newFare: Double): RideRequest {
            val updated = rides.getValue(rideId).copy(proposedFare = newFare)
            rides[rideId] = updated
            return updated
        }

        override suspend fun submitCounterOffer(
            rideId: String,
            counterOffer: Double,
            byRole: SessionRole,
        ): RideRequest {
            val updated = rides.getValue(rideId).copy(
                status = "COUNTER_OFFERED",
                proposedFare = counterOffer,
                counterOfferedBy = byRole,
            )
            rides[rideId] = updated
            return updated
        }

        override suspend fun updateRideStatus(rideId: String, status: String): RideStatus =
            throw UnsupportedOperationException()

        override fun observeRideStatus(rideId: String): StateFlow<RideStatus> =
            MutableStateFlow(RideStatus(rideId, "PENDING", "", 0f, "", 0.0))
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
