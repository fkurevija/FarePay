package com.combustiblelemonlabs.farepay.data.repository

import com.combustiblelemonlabs.farepay.data.repository.RouteDistanceCalculator
import com.combustiblelemonlabs.farepay.domain.model.RideHistory
import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.domain.repository.RideHistoryRepository
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import com.combustiblelemonlabs.farepay.domain.usecase.GetMarketRateUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TransitRateAggregatorRepositoryTest {

    private val routeDistanceCalculator = RouteDistanceCalculator()

    @Test
    fun `returns normal estimates when external providers succeed`() = runTest {
        val uber = object : UberTransitProvider(routeDistanceCalculator) {
            override suspend fun getRateEstimate(pickup: String, dropoff: String) =
                com.combustiblelemonlabs.farepay.domain.model.TransitRateEstimate("Uber", 15.0, 13.0, 17.0, "USD", null, false)
        }
        val lyft = object : LyftTransitProvider(routeDistanceCalculator) {
            override suspend fun getRateEstimate(pickup: String, dropoff: String) =
                com.combustiblelemonlabs.farepay.domain.model.TransitRateEstimate("Lyft", 14.5, 12.5, 16.5, "USD", null, false)
        }
        val taxi = TaxiMeteredProvider(PricingConfigRepository(), routeDistanceCalculator)
        val historyRepo = FakeHistoryRepo()
        val rideRepo = FakeRideRepo()
        val marketUseCase = GetMarketRateUseCase(historyRepo, rideRepo, routeDistanceCalculator)
        val historyProvider = InternalHistoryProvider(marketUseCase)

        val aggregator = TransitRateAggregatorRepository(uber, lyft, taxi, historyProvider)
        val result = aggregator.getAggregatedRates("Downtown", "Airport")

        assertFalse(result.hasReducedIntegrity)
        assertTrue(result.estimates.any { it.providerName == "Uber" })
        assertTrue(result.estimates.any { it.providerName == "Lyft" })
    }

    @Test
    fun `sets reduced integrity when external providers fail or timeout`() = runTest {
        val failingUber = object : UberTransitProvider(routeDistanceCalculator) {
            override suspend fun getRateEstimate(pickup: String, dropoff: String) =
                throw RuntimeException("Network error")
        }
        val nullLyft = object : LyftTransitProvider(routeDistanceCalculator) {
            override suspend fun getRateEstimate(pickup: String, dropoff: String) = null
        }
        val taxi = TaxiMeteredProvider(PricingConfigRepository(), routeDistanceCalculator)
        val historyRepo = FakeHistoryRepo()
        val rideRepo = FakeRideRepo()
        val marketUseCase = GetMarketRateUseCase(historyRepo, rideRepo, routeDistanceCalculator)
        val historyProvider = InternalHistoryProvider(marketUseCase)

        val aggregator = TransitRateAggregatorRepository(failingUber, nullLyft, taxi, historyProvider)
        val result = aggregator.getAggregatedRates("Downtown", "Airport")

        assertTrue(result.hasReducedIntegrity)
        assertTrue(result.estimates.any { it.providerName == "Local Cab (Estimated)" })
    }

    private class FakeHistoryRepo : RideHistoryRepository {
        override fun addCompletedRide(ride: RideHistory) {}
        override fun getCompletedRides(): List<RideHistory> = emptyList()
        override fun observeCompletedRides(): StateFlow<List<RideHistory>> = MutableStateFlow(emptyList())
    }

    private class FakeRideRepo : RideRepository {
        override suspend fun createRideRequest(rideRequest: RideRequest) = rideRequest
        override suspend fun getRide(rideId: String): RideRequest? = null
        override suspend fun getRides(): List<RideRequest> = emptyList()
        override suspend fun acceptFare(rideId: String, agreedFare: Double) = throw UnsupportedOperationException()
        override suspend fun updatePendingRideFare(rideId: String, newFare: Double) = throw UnsupportedOperationException()
        override suspend fun submitCounterOffer(rideId: String, counterOffer: Double, byRole: SessionRole) = throw UnsupportedOperationException()
        override suspend fun updateRideStatus(rideId: String, status: String) = throw UnsupportedOperationException()
        override fun observeRideStatus(rideId: String) = throw UnsupportedOperationException()
    }
}
