package com.combustiblelemonlabs.farepay.data.repository

import com.combustiblelemonlabs.farepay.data.local.RoomRideDao
import com.combustiblelemonlabs.farepay.data.remote.DefaultRideRemoteDataSource
import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/**
 * Tests the REAL [FarePayRideRepository] implementation (not a hand-rolled fake),
 * covering create/get round-trips, status observation, and the single-source
 * driver profile returned by [FarePayRideRepository.getDriverProfile].
 */
class FarePayRideRepositoryRealTest {

    private val repository = FarePayRideRepository(
        DefaultRideRemoteDataSource(),
        stubRideDao(),
    )

    @Test
    fun createThenGet_returnsTheRide() = runTest {
        val ride = RideRequest(
            id = "r1",
            pickup = "123 Main St",
            dropoff = "456 Oak Ave",
            proposedFare = 12.5,
            status = "REQUESTED",
        )
        val created = repository.createRideRequest(ride)
        assertEquals("r1", created.id)

        val fetched = repository.getRide("r1")
        assertNotNull(fetched)
        val f = checkNotNull(fetched)
        assertEquals("123 Main St", f.pickup)
        assertEquals(12.5, f.proposedFare, 0.001)
    }

    @Test
    fun getUnknownRide_returnsNull() = runTest {
        assertNull(repository.getRide("does-not-exist"))
    }

    @Test
    fun updateRideStatus_andObserve_andGetDriverProfile_useSingleSourceDriver() = runTest {
        repository.createRideRequest(
            RideRequest(
                id = "r2",
                pickup = "Pickup",
                dropoff = "Dropoff",
                proposedFare = 9.0,
                status = "REQUESTED",
            ),
        )

        // Before any status update, the observed flow exposes the default PENDING state.
        val initial = repository.observeRideStatus("r2").first()
        assertEquals("PENDING", initial.status)

        val updated = repository.updateRideStatus("r2", "IN_PROGRESS")
        assertEquals("IN_PROGRESS", updated.status)
        assertEquals(9.0, updated.agreedFare, 0.001)
        // Driver profile comes from the single source (sampleDriver), not the route.
        assertEquals("Driver Alex", updated.driverName)
        assertEquals(4.8f, updated.driverRating, 0.001f)
        assertEquals("Toyota Camry · ABC-1234", updated.vehicleInfo)

        // The observed flow reflects the update.
        val observed = repository.observeRideStatus("r2").first()
        assertEquals("IN_PROGRESS", observed.status)

        // getDriverProfile returns the same single-source driver.
        val driver = repository.getDriverProfile("r2")
        assertEquals("Driver Alex", driver.driverName)
        assertEquals(4.8f, driver.driverRating, 0.001f)
        assertEquals("Toyota Camry · ABC-1234", driver.vehicleInfo)
    }
}

private fun stubRideDao(): RoomRideDao = object : RoomRideDao {
    override suspend fun upsertRide(ride: com.combustiblelemonlabs.farepay.data.local.RideEntity) {}
    override suspend fun getRide(rideId: String): com.combustiblelemonlabs.farepay.data.local.RideEntity? = null
    override fun getAllRides(): Flow<List<com.combustiblelemonlabs.farepay.data.local.RideEntity>> = kotlinx.coroutines.flow.emptyFlow()
    override suspend fun deleteAllRides() {}
}
