package com.combustiblelemonlabs.farepay.viewmodel

import com.combustiblelemonlabs.farepay.data.SessionStateHolder
import com.combustiblelemonlabs.farepay.domain.model.NegotiationState
import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.RideStatus
import com.combustiblelemonlabs.farepay.domain.repository.NegotiationRepository
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import com.combustiblelemonlabs.farepay.domain.usecase.AcceptFareUseCase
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
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class FareNegotiationViewModelTest {

    @BeforeEach
        fun setMainDispatcher() {
            Dispatchers.setMain(Dispatchers.Default)
        }

    @AfterEach
    fun clearMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun `adjustCounterOffer adds delta to proposed fare when counterOffer is empty`() {
        val dummyRideRepo = object : RideRepository {
            override suspend fun createRideRequest(rideRequest: RideRequest) =
                rideRequest

            override suspend fun getRide(rideId: String) = null
            override suspend fun acceptFare(rideId: String, agreedFare: Double) =
                throw UnsupportedOperationException()

            override suspend fun submitCounterOffer(rideId: String, counterOffer: Double) =
                throw UnsupportedOperationException()

            override suspend fun updateRideStatus(rideId: String, status: String) =
                            throw UnsupportedOperationException()

                        override suspend fun getRides(): List<RideRequest> = emptyList()

                        override suspend fun clearRides() = Unit

            override fun observeRideStatus(rideId: String): StateFlow<com.combustiblelemonlabs.farepay.domain.model.RideStatus> =
                throw UnsupportedOperationException()
        }
        val dummyNegRepo = object : NegotiationRepository {
            override suspend fun negotiateFare(negotiationState: NegotiationState) =
                negotiationState

            override suspend fun matchRide(rideId: String) =
                NegotiationState("1", "rider", "driver", 15.0)

            override fun observeNegotiationState(rideId: String): StateFlow<NegotiationState> =
                            MutableStateFlow(NegotiationState("1", "rider", "driver", 15.0))

                        override suspend fun clearNegotiations() = Unit

                        override suspend fun hasNegotiations(): Boolean = false
                    }
        val viewModel = FareNegotiationViewModel(
                    SessionStateHolder(),
                    AcceptFareUseCase(dummyRideRepo),
                    SubmitCounterOfferUseCase(dummyRideRepo),
                    MatchRideUseCase(dummyNegRepo)
                )
        viewModel.updateRideDetails("ride_1", "A", "B", "10.00")

        viewModel.adjustCounterOffer(2.0)
        assertEquals("12.00", viewModel.uiState.value.counterOffer)

        viewModel.adjustCounterOffer(-5.0)
        assertEquals("7.00", viewModel.uiState.value.counterOffer)
    }

    @Test
    fun `adjustCounterOfferPercent adjusts by percentage`() {
        val dummyRideRepo = object : RideRepository {
            override suspend fun createRideRequest(rideRequest: com.combustiblelemonlabs.farepay.domain.model.RideRequest) =
                rideRequest

            override suspend fun getRide(rideId: String) = null
            override suspend fun acceptFare(rideId: String, agreedFare: Double) =
                throw UnsupportedOperationException()

            override suspend fun submitCounterOffer(rideId: String, counterOffer: Double) =
                throw UnsupportedOperationException()

            override suspend fun updateRideStatus(rideId: String, status: String) =
                            throw UnsupportedOperationException()

                        override suspend fun getRides(): List<RideRequest> = emptyList()

                        override suspend fun clearRides() = Unit

            override fun observeRideStatus(rideId: String): StateFlow<com.combustiblelemonlabs.farepay.domain.model.RideStatus> =
                throw UnsupportedOperationException()
        }
        val dummyNegRepo = object : NegotiationRepository {
            override suspend fun negotiateFare(negotiationState: NegotiationState) =
                negotiationState

            override suspend fun matchRide(rideId: String) =
                NegotiationState("1", "rider", "driver", 15.0)

            override fun observeNegotiationState(rideId: String): StateFlow<NegotiationState> =
                            MutableStateFlow(NegotiationState("1", "rider", "driver", 15.0))

                        override suspend fun clearNegotiations() = Unit

                        override suspend fun hasNegotiations(): Boolean = false
                    }
        val viewModel = FareNegotiationViewModel(
                    SessionStateHolder(),
                    AcceptFareUseCase(dummyRideRepo),
                    SubmitCounterOfferUseCase(dummyRideRepo),
                    MatchRideUseCase(dummyNegRepo)
                )
        viewModel.updateRideDetails("ride_1", "A", "B", "20.00")

        viewModel.adjustCounterOfferPercent(10)
        assertEquals("22.00", viewModel.uiState.value.counterOffer)

        viewModel.adjustCounterOfferPercent(-10)
                assertEquals("19.80", viewModel.uiState.value.counterOffer)
            }

            @Test
                fun `acceptFare records the agreed fare and reports matched`() = runBlocking {
                    val rideRepository = FakeRideRepository()
                    val viewModel = FareNegotiationViewModel(
                                            SessionStateHolder(),
                                            AcceptFareUseCase(rideRepository),
                                            SubmitCounterOfferUseCase(rideRepository),
                                            MatchRideUseCase(FakeNegotiationRepository()),
                                        )
                    viewModel.updateRideDetails("ride_1", "A", "B", "18.00")

                    viewModel.acceptFare()
                    delay(300.milliseconds)

                    val state = viewModel.uiState.value
                    assertEquals("18.00", state.proposedFare)
                    assertEquals(NegotiationStatus.Matched, state.negotiationStatus)
                    assertEquals(18.0, rideRepository.acceptedFare, 0.001)
                    assertEquals("ACCEPTED", rideRepository.rides.getValue("ride_1").status)
                }

                @Test
                fun `submitCounterOffer updates the proposed fare`() = runBlocking {
                    val rideRepository = FakeRideRepository()
                    val viewModel = FareNegotiationViewModel(
                                            SessionStateHolder(),
                                            AcceptFareUseCase(rideRepository),
                                            SubmitCounterOfferUseCase(rideRepository),
                                            MatchRideUseCase(FakeNegotiationRepository()),
                                        )
                    viewModel.updateRideDetails("ride_1", "A", "B", "20.00")
                    viewModel.updateCounterOffer("12.00")

                    viewModel.submitCounterOffer()
                    delay(300)

                    val state = viewModel.uiState.value
                    assertEquals("12.00", state.proposedFare)
                    assertEquals("", state.counterOffer)
                    assertEquals(NegotiationStatus.Pending, state.negotiationStatus)
                    assertEquals("COUNTER_OFFERED", rideRepository.rides.getValue("ride_1").status)
                }

            private class FakeRideRepository : RideRepository {
                val rides = mutableMapOf(
                    "ride_1" to RideRequest(
                        id = "ride_1",
                        pickup = "A",
                        dropoff = "B",
                        proposedFare = 20.0,
                        status = "PENDING",
                    )
                )
                var acceptedFare: Double = 0.0

                override suspend fun createRideRequest(rideRequest: RideRequest): RideRequest = rideRequest

                override suspend fun getRide(rideId: String): RideRequest? = rides[rideId]

                override suspend fun getRides(): List<RideRequest> = rides.values.toList()

                override suspend fun acceptFare(rideId: String, agreedFare: Double): RideRequest {
                    acceptedFare = agreedFare
                    val updated = rides.getValue(rideId).copy(status = "ACCEPTED", proposedFare = agreedFare)
                    rides[rideId] = updated
                    return updated
                }

                override suspend fun submitCounterOffer(rideId: String, counterOffer: Double): RideRequest {
                    val updated = rides.getValue(rideId).copy(status = "COUNTER_OFFERED", proposedFare = counterOffer)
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
                        )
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
                                        )
                                    )

                                override suspend fun clearNegotiations() = Unit

                                override suspend fun hasNegotiations(): Boolean = false
                            }
        }
