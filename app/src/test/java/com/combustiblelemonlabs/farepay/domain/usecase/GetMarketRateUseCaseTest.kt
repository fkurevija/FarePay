package com.combustiblelemonlabs.farepay.domain.usecase

import com.combustiblelemonlabs.farepay.data.location.DeviceLocationProvider
import com.combustiblelemonlabs.farepay.data.repository.RouteDistanceCalculator
import com.combustiblelemonlabs.farepay.domain.model.MarketComparisonStatus
import com.combustiblelemonlabs.farepay.domain.model.RideHistory
import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.domain.repository.RideHistoryRepository
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant

class GetMarketRateUseCaseTest {

    private val distanceCalculator = object : RouteDistanceCalculator() {
        override suspend fun getRouteDistanceMiles(pickup: String, dropoff: String): Double = 5.0
    }

    @Test
    fun `returns default stats when history is empty`() = runTest {
        val historyRepo = FakeRideHistoryRepository(emptyList())
        val rideRepo = FakeRideRepository(emptyList())
        val useCase = GetMarketRateUseCase(historyRepo, rideRepo, distanceCalculator)

        val summary = useCase(pickup = "Downtown", dropoff = "Airport", proposedFare = 18.50)

        assertEquals(17.75, summary.averageFare, 0.01)
        assertEquals(0, summary.sampleCount)
        assertEquals(MarketComparisonStatus.FAIR_MARKET, summary.comparisonStatus)
    }

    @Test
    fun `calculates average min max and median correctly`() = runTest {
        val history = listOf(
            RideHistory("r1", "Downtown", "Airport", 10.0, "COMPLETED", Instant.now(), "Driver A", 4.8f),
            RideHistory("r2", "Downtown", "Airport", 20.0, "COMPLETED", Instant.now(), "Driver B", 4.9f),
            RideHistory("r3", "Downtown", "Airport", 30.0, "COMPLETED", Instant.now(), "Driver C", 5.0f),
        )
        val historyRepo = FakeRideHistoryRepository(history)
        val rideRepo = FakeRideRepository(emptyList())
        val useCase = GetMarketRateUseCase(historyRepo, rideRepo, distanceCalculator)

        val summary = useCase(pickup = "Downtown", dropoff = "Airport", proposedFare = 20.0)

        assertEquals(19.1, summary.averageFare, 0.01)
        assertEquals(20.0, summary.medianFare)
        assertEquals(10.0, summary.minFare)
        assertEquals(30.0, summary.maxFare)
        assertEquals(3, summary.sampleCount)
        assertEquals(MarketComparisonStatus.FAIR_MARKET, summary.comparisonStatus)
    }

    @Test
    fun `correctly evaluates UNDER_MARKET status when proposed fare is low`() = runTest {
        val history = listOf(
            RideHistory("r1", "City", "Suburb", 20.0, "COMPLETED", Instant.now(), "Driver A", 4.8f),
            RideHistory("r2", "City", "Suburb", 20.0, "COMPLETED", Instant.now(), "Driver B", 4.9f),
        )
        val historyRepo = FakeRideHistoryRepository(history)
        val rideRepo = FakeRideRepository(emptyList())
        val useCase = GetMarketRateUseCase(historyRepo, rideRepo, distanceCalculator)

        // $10 is 50% below $20 average
        val summary = useCase(pickup = "City", dropoff = "Suburb", proposedFare = 10.0)

        assertEquals(MarketComparisonStatus.UNDER_MARKET, summary.comparisonStatus)
    }

    @Test
    fun `correctly evaluates ABOVE_MARKET status when proposed fare is high`() = runTest {
        val history = listOf(
            RideHistory("r1", "City", "Suburb", 20.0, "COMPLETED", Instant.now(), "Driver A", 4.8f),
            RideHistory("r2", "City", "Suburb", 20.0, "COMPLETED", Instant.now(), "Driver B", 4.9f),
        )
        val historyRepo = FakeRideHistoryRepository(history)
        val rideRepo = FakeRideRepository(emptyList())
        val useCase = GetMarketRateUseCase(historyRepo, rideRepo, distanceCalculator)

        // $30 is 50% above $20 average
        val summary = useCase(pickup = "City", dropoff = "Suburb", proposedFare = 30.0)

        assertEquals(MarketComparisonStatus.ABOVE_MARKET, summary.comparisonStatus)
    }

    private class FakeRideHistoryRepository(private val rides: List<RideHistory>) : RideHistoryRepository {
        override fun addCompletedRide(ride: RideHistory) {}
        override fun getCompletedRides(): List<RideHistory> = rides
        override fun observeCompletedRides(): StateFlow<List<RideHistory>> = MutableStateFlow(rides)
    }

    private class FakeRideRepository(private val activeRides: List<RideRequest>) : RideRepository {
        override suspend fun createRideRequest(rideRequest: RideRequest): RideRequest = rideRequest
        override suspend fun getRide(rideId: String): RideRequest? = activeRides.firstOrNull { it.id == rideId }
        override suspend fun getRides(): List<RideRequest> = activeRides
        override suspend fun acceptFare(rideId: String, agreedFare: Double): RideRequest = throw UnsupportedOperationException()
        override suspend fun updatePendingRideFare(rideId: String, newFare: Double): RideRequest = throw UnsupportedOperationException()
        override suspend fun submitCounterOffer(rideId: String, counterOffer: Double, byRole: SessionRole): RideRequest = throw UnsupportedOperationException()
        override suspend fun updateRideStatus(rideId: String, status: String): com.combustiblelemonlabs.farepay.domain.model.RideStatus = throw UnsupportedOperationException()
        override fun observeRideStatus(rideId: String): StateFlow<com.combustiblelemonlabs.farepay.domain.model.RideStatus> = throw UnsupportedOperationException()
    }
}
