package com.combustiblelemonlabs.farepay.viewmodel

import com.combustiblelemonlabs.farepay.data.SessionStateHolder
import com.combustiblelemonlabs.farepay.domain.model.NegotiationState
import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.RideStatus
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.domain.repository.NegotiationRepository
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import com.combustiblelemonlabs.farepay.domain.usecase.AcceptFareUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.MatchRideUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.SubmitCounterOfferUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.Locale

@OptIn(ExperimentalCoroutinesApi::class)
class FareNegotiationViewModelTest {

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
        viewModel = FareNegotiationViewModel(
            sessionStateHolder,
            AcceptFareUseCase(rideRepository),
            SubmitCounterOfferUseCase(rideRepository),
            MatchRideUseCase(negotiationRepository),
            rideRepository,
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
    fun `driver can accept a pending ride`() = runBlocking {
        loadRide(SessionRole.DRIVER, fare = 18.0)

        viewModel.acceptFare()
        delay(300)

        val ride = rideRepository.rides.getValue("ride_1")
        assertEquals("ACCEPTED", ride.status)
        assertEquals(18.0, rideRepository.acceptedFare, 0.001)
        assertEquals(NegotiationStatus.Matched, viewModel.uiState.value.negotiationStatus)
    }

    @Test
    fun `driver can counter a pending ride`() = runBlocking {
        loadRide(SessionRole.DRIVER)

        viewModel.updateCounterOffer("12.00")
        viewModel.submitCounterOffer()
        delay(300)

        val ride = rideRepository.rides.getValue("ride_1")
        assertEquals("COUNTER_OFFERED", ride.status)
        assertEquals(SessionRole.DRIVER, ride.counterOfferedBy)
        assertEquals("12.00", viewModel.uiState.value.proposedFare)
        assertFalse(viewModel.uiState.value.canNegotiate)
        assertEquals(
            "Counter sent. Waiting for the rider to respond.",
            viewModel.uiState.value.actionMessage,
        )
    }

    @Test
    fun `rider cannot accept a pending ride`() = runBlocking {
        loadRide(SessionRole.RIDER)

        viewModel.acceptFare()
        delay(300)

        val ride = rideRepository.rides.getValue("ride_1")
        assertEquals("PENDING", ride.status)
        assertNull(ride.counterOfferedBy)
        assertEquals(0.0, rideRepository.acceptedFare, 0.001)
        assertFalse(viewModel.uiState.value.canNegotiate)
        assertEquals(
            "Waiting for a driver to respond to your request.",
            viewModel.uiState.value.actionMessage,
        )
    }

    @Test
    fun `rider cannot counter a pending ride`() = runBlocking {
        loadRide(SessionRole.RIDER)

        viewModel.updateCounterOffer("12.00")
        viewModel.submitCounterOffer()
        delay(300)

        val ride = rideRepository.rides.getValue("ride_1")
        assertEquals("PENDING", ride.status)
        assertNull(ride.counterOfferedBy)
        assertEquals(18.0, ride.proposedFare, 0.001)
        assertFalse(viewModel.uiState.value.canNegotiate)
        assertEquals(
            "Waiting for a driver to respond to your request.",
            viewModel.uiState.value.actionMessage,
        )
    }

    @Test
    fun `rider can accept a driver counter`() = runBlocking {
        loadRide(
            role = SessionRole.RIDER,
            status = "COUNTER_OFFERED",
            fare = 12.0,
            counterOfferedBy = SessionRole.DRIVER,
        )

        viewModel.acceptFare()
        delay(300)

        val ride = rideRepository.rides.getValue("ride_1")
        assertEquals("ACCEPTED", ride.status)
        assertEquals(12.0, rideRepository.acceptedFare, 0.001)
        assertEquals(NegotiationStatus.Matched, viewModel.uiState.value.negotiationStatus)
    }

    @Test
    fun `driver can accept a rider counter`() = runBlocking {
        loadRide(
            role = SessionRole.DRIVER,
            status = "COUNTER_OFFERED",
            fare = 12.0,
            counterOfferedBy = SessionRole.RIDER,
        )

        viewModel.acceptFare()
        delay(300)

        val ride = rideRepository.rides.getValue("ride_1")
        assertEquals("ACCEPTED", ride.status)
        assertEquals(12.0, rideRepository.acceptedFare, 0.001)
        assertEquals(NegotiationStatus.Matched, viewModel.uiState.value.negotiationStatus)
    }

    @Test
    fun `rider cannot counter after already countering`() = runBlocking {
        loadRide(
            role = SessionRole.RIDER,
            status = "COUNTER_OFFERED",
            fare = 12.0,
            counterOfferedBy = SessionRole.RIDER,
        )

        viewModel.updateCounterOffer("10.00")
        viewModel.submitCounterOffer()
        delay(300)

        val ride = rideRepository.rides.getValue("ride_1")
        assertEquals("COUNTER_OFFERED", ride.status)
        assertEquals(SessionRole.RIDER, ride.counterOfferedBy)
        assertEquals(12.0, ride.proposedFare, 0.001)
        assertFalse(viewModel.uiState.value.canNegotiate)
        assertEquals(
            "Counter sent. Waiting for the driver to respond.",
            viewModel.uiState.value.actionMessage,
        )
    }

    private fun loadRide(
        role: SessionRole,
        status: String = "PENDING",
        fare: Double = 18.0,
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

        override suspend fun updateRideStatus(rideId: String, status: String): RideStatus = TODO()

        override fun observeRideStatus(rideId: String): StateFlow<RideStatus> =
            MutableStateFlow(
                RideStatus(
                    rideId = rideId,
                    status = "",
                    driverName = "",
                    driverRating = 0f,
                    vehicleInfo = "",
                    agreedFare = 0.0,
                ),
            )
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
                    proposedFare = 15.0,
                    status = "MATCHED",
                ),
            )

        override suspend fun clearNegotiations() = Unit

        override suspend fun hasNegotiations(): Boolean = false
    }
}
