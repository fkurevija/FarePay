package com.combustiblelemonlabs.farepay.viewmodel

import com.combustiblelemonlabs.farepay.data.repository.RouteDistanceCalculator
import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.domain.repository.RideHistoryRepository
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import com.combustiblelemonlabs.farepay.domain.usecase.GetMarketRateUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class DriverDashboardViewModelTest {

    private val routeDistanceCalculator = RouteDistanceCalculator()

    @BeforeEach
    fun setMainDispatcher() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterEach
    fun clearMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun `sorting and filtering rides works correctly`() = runBlocking {
        val now = Instant.now()
        val rides = listOf(
            RideRequest("1", "A", "B", 10.0, "PENDING", now.minusSeconds(10)),
            RideRequest("2", "C", "D", 25.0, "PENDING", now.minusSeconds(5)),
            RideRequest("3", "E", "F", 15.0, "ACCEPTED", now)
        )
        val dummyRepo = object : RideRepository {
            override suspend fun createRideRequest(rideRequest: RideRequest) = rideRequest
            override suspend fun getRide(rideId: String) = null
            override suspend fun getRides() = rides
            override suspend fun acceptFare(rideId: String, agreedFare: Double) =
                throw UnsupportedOperationException()

            override suspend fun updatePendingRideFare(rideId: String, newFare: Double) =
                throw UnsupportedOperationException()

            override suspend fun submitCounterOffer(rideId: String, counterOffer: Double, byRole: SessionRole) =
                throw UnsupportedOperationException()

            override suspend fun updateRideStatus(rideId: String, status: String) =
                throw UnsupportedOperationException()

            override fun observeRideStatus(rideId: String): StateFlow<com.combustiblelemonlabs.farepay.domain.model.RideStatus> =
                throw UnsupportedOperationException()
        }

        val dummyHistoryRepo = object : RideHistoryRepository {
            override fun addCompletedRide(ride: com.combustiblelemonlabs.farepay.domain.model.RideHistory) {}
            override fun getCompletedRides() = emptyList<com.combustiblelemonlabs.farepay.domain.model.RideHistory>()
            override fun observeCompletedRides(): StateFlow<List<com.combustiblelemonlabs.farepay.domain.model.RideHistory>> = MutableStateFlow(emptyList())
        }
        val getMarketRateUseCase = GetMarketRateUseCase(dummyHistoryRepo, dummyRepo, routeDistanceCalculator)

        val viewModel = DriverDashboardViewModel(dummyRepo, getMarketRateUseCase)

        viewModel.setSortOption(RideSortOption.HIGHEST_FARE)
        assertEquals(25.0, viewModel.uiState.value.rides[0].proposedFare)
        assertEquals(10.0, viewModel.uiState.value.rides.last().proposedFare)

        viewModel.setSortOption(RideSortOption.LOWEST_FARE)
        assertEquals(10.0, viewModel.uiState.value.rides[0].proposedFare)
        assertEquals(25.0, viewModel.uiState.value.rides.last().proposedFare)

        viewModel.setFilterOption(RideFilterOption.ACCEPTED)
        assertEquals(1, viewModel.uiState.value.rides.size)
        assertEquals("3", viewModel.uiState.value.rides[0].id)
    }
}
