package com.combustiblelemonlabs.farepay.viewmodel

import com.combustiblelemonlabs.farepay.data.repository.FarePayRideHistoryRepository
import com.combustiblelemonlabs.farepay.domain.model.RideHistory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class RideHistoryViewModelTest {

    @Test
    fun `adds completed ride and exposes it in history`() = runBlocking {
        Dispatchers.setMain(Dispatchers.Default)
        try {
            val repo = FarePayRideHistoryRepository()
            val vm = RideHistoryViewModel(repo)

            val ride = RideHistory(
                rideId = "ride_1",
                pickup = "123 Main St",
                dropoff = "456 Oak Ave",
                agreedFare = 18.50,
                status = "COMPLETED",
                completedAt = Instant.now(),
                driverName = "Driver Alex",
                driverRating = 4.8f,
            )

            vm.addCompletedRide(ride)

            // ViewModel updates happen on viewModelScope; poll until the state reflects
            // the added ride instead of assuming a fixed duration.
            withTimeout(5.seconds) {
                while (vm.rideHistory.value.isEmpty()) delay(5.milliseconds)
            }

            val history = vm.rideHistory.value
            assertTrue(history.isNotEmpty(), "history should contain the added ride")
            assertEquals(1, history.size)
            assertEquals("ride_1", history[0].rideId)
            assertEquals("Driver Alex", history[0].driverName)
            assertEquals(4.8f, history[0].driverRating)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
