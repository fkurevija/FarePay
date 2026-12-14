package com.combustiblelemonlabs.farepay.viewmodel

import com.combustiblelemonlabs.farepay.data.SessionStateHolder
import com.combustiblelemonlabs.farepay.data.remote.DefaultSessionRemoteDataSource
import com.combustiblelemonlabs.farepay.domain.model.NegotiationState
import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.RideStatus
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.domain.repository.NegotiationRepository
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import com.combustiblelemonlabs.farepay.domain.usecase.ClearSessionDataUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RoleSelectionViewModelTest {

    private val dispatcher: TestDispatcher = kotlinx.coroutines.test.UnconfinedTestDispatcher()

    @BeforeEach
    fun setMainDispatcher() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterEach
    fun clearMainDispatcher() {
        Dispatchers.resetMain()
    }

    @Test
    fun `switching role with rides warns and keeps data on cancel`() = runTest {
        val rides = FakeRideRepository()
        rides.rides["ride_1"] = RideRequest("ride_1", "A", "B", 10.0, "PENDING")
        val negRepo = FakeNegotiationRepository()
        val holder = SessionStateHolder(rides, negRepo, DefaultSessionRemoteDataSource())
        holder.setRole(SessionRole.RIDER)
        val viewModel = createViewModel(holder, rides, FakeNegotiationRepository())

        viewModel.onRoleSelected(SessionRole.DRIVER)
        advanceUntilIdle()

        assertEquals(SessionRole.DRIVER, viewModel.uiState.value.pendingRole)
        assertTrue(viewModel.uiState.value.showSwitchDialog)
        assertEquals(1, rides.rides.size)
        assertEquals(SessionRole.RIDER, holder.role.value)

        viewModel.dismissSwitch()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.pendingRole)
        assertFalse(viewModel.uiState.value.showSwitchDialog)
        assertEquals(1, rides.rides.size)
        assertEquals(SessionRole.RIDER, holder.role.value)
    }

    @Test
    fun `confirming switch clears rides and negotiates then switches role`() = runTest {
        val rides = FakeRideRepository()
        rides.rides["ride_1"] = RideRequest("ride_1", "A", "B", 10.0, "PENDING")
        val negotiations = FakeNegotiationRepository()
        negotiations.states["ride_1"] = NegotiationState(
            rideId = "ride_1",
            riderId = "rider",
            driverId = "driver",
            proposedFare = 10.0,
        )
        val holder = SessionStateHolder(rides, negotiations, DefaultSessionRemoteDataSource())
        holder.setRole(SessionRole.RIDER)
        val viewModel = createViewModel(holder, rides, negotiations)

        viewModel.onRoleSelected(SessionRole.DRIVER)
        advanceUntilIdle()
        viewModel.confirmSwitch()
        advanceUntilIdle()

        assertEquals(SessionRole.DRIVER, holder.role.value)
        assertNull(viewModel.uiState.value.pendingRole)
        assertFalse(viewModel.uiState.value.showSwitchDialog)
        assertTrue(rides.rides.isEmpty())
        assertTrue(negotiations.states.isEmpty())
    }

    @Test
    fun `switching role without session data happens immediately`() = runTest {
        val holder = SessionStateHolder(FakeRideRepository(), FakeNegotiationRepository(), DefaultSessionRemoteDataSource())
        holder.setRole(SessionRole.RIDER)
        val viewModel = createViewModel(holder, FakeRideRepository(), FakeNegotiationRepository())

        viewModel.onRoleSelected(SessionRole.DRIVER)
        advanceUntilIdle()

        assertEquals(SessionRole.DRIVER, holder.role.value)
        assertFalse(viewModel.uiState.value.showSwitchDialog)
        assertNull(viewModel.uiState.value.pendingRole)
    }

    private fun createViewModel(
        holder: SessionStateHolder,
        rides: RideRepository,
        negotiations: NegotiationRepository,
    ) = RoleSelectionViewModel(
        holder,
        ClearSessionDataUseCase(rides, negotiations),
        rides,
        negotiations,
    )

    private class FakeRideRepository : RideRepository {
        val rides = mutableMapOf<String, RideRequest>()

        override suspend fun createRideRequest(rideRequest: RideRequest): RideRequest {
            rides[rideRequest.id] = rideRequest
            return rideRequest
        }

        override suspend fun getRide(rideId: String): RideRequest? = rides[rideId]

        override suspend fun getRides(): List<RideRequest> = rides.values.toList()

        override suspend fun clearRides() {
            rides.clear()
        }

        override suspend fun acceptFare(rideId: String, agreedFare: Double): RideRequest = TODO()

        override suspend fun updatePendingRideFare(rideId: String, newFare: Double): RideRequest = TODO()

        override suspend fun submitCounterOffer(rideId: String, counterOffer: Double, byRole: SessionRole): RideRequest = TODO()

        override suspend fun updateRideStatus(rideId: String, status: String): RideStatus = TODO()

        override fun observeRideStatus(rideId: String): StateFlow<RideStatus> = TODO()
    }

    private class FakeNegotiationRepository : NegotiationRepository {
        val states = mutableMapOf<String, NegotiationState>()

        override suspend fun negotiateFare(negotiationState: NegotiationState): NegotiationState {
            states[negotiationState.rideId] = negotiationState
            return negotiationState
        }

        override suspend fun matchRide(rideId: String): NegotiationState = states.getValue(rideId)

        override suspend fun clearNegotiations() {
            states.clear()
        }

        override suspend fun hasNegotiations(): Boolean = states.isNotEmpty()

        override fun observeNegotiationState(rideId: String): StateFlow<NegotiationState> = TODO()
    }
}