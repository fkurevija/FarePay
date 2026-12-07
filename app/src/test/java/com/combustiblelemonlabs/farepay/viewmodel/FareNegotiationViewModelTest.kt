package com.combustiblelemonlabs.farepay.viewmodel

import com.combustiblelemonlabs.farepay.domain.model.NegotiationState
import com.combustiblelemonlabs.farepay.domain.repository.NegotiationRepository
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import com.combustiblelemonlabs.farepay.domain.usecase.AcceptFareUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.MatchRideUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.SubmitCounterOfferUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FareNegotiationViewModelTest {

    @Test
    fun `adjustCounterOffer adds delta to proposed fare when counterOffer is empty`() {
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
        }
        val viewModel = FareNegotiationViewModel(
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
        }
        val viewModel = FareNegotiationViewModel(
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
}
