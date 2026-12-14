package com.combustiblelemonlabs.farepay.data.repository

import com.combustiblelemonlabs.farepay.data.local.RoomRideDao
import com.combustiblelemonlabs.farepay.data.remote.RideRemoteDataSource
import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.RideStatus
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import java.time.Instant

/**
 * Verifies [FarePayRideRepository] delegates create/get/accept/counter/status to a
 * real [RideRemoteDataSource] implementation instead of falling back to the local cache,
 * and that remote ride changes are merged into local state via last-write-wins conflict
 * resolution.
 *
 * The fake remote source records each call and returns a distinct value, so we can
 * confirm the repository passes calls through rather than handling them locally.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FarePayRideRepositoryRemoteTest {

    @Test
    fun createRideRequest_delegatesToRemote() = runTest {
        val remote = FakeRideRemoteDataSource()
        val repository = FarePayRideRepository(remote, stubRideDao())

        val ride = RideRequest(
            id = "r1",
            pickup = "Pickup",
            dropoff = "Dropoff",
            proposedFare = 10.0,
            status = "REQUESTED",
        )
        remote.createResult = ride

        val created = repository.createRideRequest(ride)

        assertEquals(1, remote.createCalls)
        assertNotNull(created)
        assertEquals("r1", created.id)
    }

    @Test
    fun getRide_delegatesToRemote() = runTest {
        val remote = FakeRideRemoteDataSource()
        val repository = FarePayRideRepository(remote, stubRideDao())

        val ride = RideRequest(
            id = "r2",
            pickup = "Pickup",
            dropoff = "Dropoff",
            proposedFare = 10.0,
            status = "REQUESTED",
        )
        remote.getResult = ride

        val fetched = checkNotNull(repository.getRide("r2"))

        assertEquals(1, remote.getCalls)
        assertNotNull(fetched)
        assertEquals("r2", fetched.id)
    }

    @Test
    fun getRides_delegatesToRemote() = runTest {
        val remote = FakeRideRemoteDataSource()
        val repository = FarePayRideRepository(remote, stubRideDao())

        val rides = listOf(
            RideRequest("r1", "A", "B", 10.0, "REQUESTED"),
            RideRequest("r2", "C", "D", 20.0, "REQUESTED"),
        )
        remote.getAllResult = rides

        val fetched = repository.getRides()

        assertEquals(1, remote.getAllCalls)
        assertEquals(2, fetched.size)
    }

    @Test
    fun acceptFare_delegatesToRemote() = runTest {
        val remote = FakeRideRemoteDataSource()
        val repository = FarePayRideRepository(remote, stubRideDao())

        val accepted = RideRequest(
            id = "r3",
            pickup = "Pickup",
            dropoff = "Dropoff",
            proposedFare = 15.0,
            status = "ACCEPTED",
        )
        remote.acceptResult = accepted

        val result = repository.acceptFare("r3", 15.0)

        assertEquals(1, remote.acceptCalls)
        assertEquals("ACCEPTED", result.status)
        assertEquals(15.0, result.proposedFare, 0.001)
    }

    @Test
    fun submitCounterOffer_delegatesToRemote() = runTest {
        val remote = FakeRideRemoteDataSource()
        val repository = FarePayRideRepository(remote, stubRideDao())

        val countered = RideRequest(
            id = "r4",
            pickup = "Pickup",
            dropoff = "Dropoff",
            proposedFare = 14.0,
            status = "COUNTER_OFFERED",
            counterOfferedBy = SessionRole.DRIVER,
        )
        remote.counterResult = countered

        val result = repository.submitCounterOffer("r4", 14.0, SessionRole.DRIVER)

        assertEquals(1, remote.counterCalls)
        assertEquals("COUNTER_OFFERED", result.status)
        assertEquals(SessionRole.DRIVER, result.counterOfferedBy)
    }

    @Test
    fun updateRideStatus_delegatesToRemote() = runTest {
        val remote = FakeRideRemoteDataSource()
        val repository = FarePayRideRepository(remote, stubRideDao())

        val status = RideStatus(
            rideId = "r5",
            status = "IN_PROGRESS",
            driverName = "Driver Alex",
            driverRating = 4.8f,
            vehicleInfo = "Toyota Camry · ABC-1234",
            agreedFare = 10.0,
        )
        remote.updateStatusResult = status

        val result = repository.updateRideStatus("r5", "IN_PROGRESS")

        assertEquals(1, remote.updateStatusCalls)
        assertEquals("IN_PROGRESS", result.status)
        assertEquals("Driver Alex", result.driverName)
    }

    @Test
    fun observeRideStatus_stillWorksLocally() = runTest {
        val remote = FakeRideRemoteDataSource()
        val repository = FarePayRideRepository(remote, stubRideDao())

        repository.createRideRequest(
            RideRequest(
                id = "r6",
                pickup = "Pickup",
                dropoff = "Dropoff",
                proposedFare = 10.0,
                status = "REQUESTED",
            ),
        )

        val observed = repository.observeRideStatus("r6").first()
        assertEquals("PENDING", observed.status)
    }

    @Test
    fun remoteRideNewerThanLocal_replacesLocal() = runTest {
        val remote = FakeRideRemoteDataSource()
        val repository = FarePayRideRepository(remote, stubRideDao())

        // Create a ride locally with an old timestamp
        val oldTime = Instant.now().minusSeconds(3600)
        val localRide = RideRequest(
            id = "r7",
            pickup = "Local Pickup",
            dropoff = "Local Dropoff",
            proposedFare = 10.0,
            status = "REQUESTED",
            createdAt = oldTime,
            updatedAt = oldTime,
        )
        repository.createRideRequest(localRide)

        // Remote sends a newer version of the same ride
        val newTime = Instant.now()
        val remoteRide = localRide.copy(
            status = "ACCEPTED",
            proposedFare = 15.0,
            version = 2,
            updatedAt = newTime,
        )
        remote.emitRideChange(remoteRide)
        // Wait for the repository's Dispatchers.Default coroutine to process the merge.
        runBlocking(Dispatchers.Default) { delay(200) }

        // Local cache should reflect the remote update
        val fetched = checkNotNull(repository.getRide("r7"))
        assertEquals("ACCEPTED", fetched.status)
        assertEquals(15.0, fetched.proposedFare, 0.001)
        assertEquals(2, fetched.version)
    }

    @Test
    fun remoteRideOlderThanLocal_isIgnored() = runTest {
        val remote = FakeRideRemoteDataSource()
        val repository = FarePayRideRepository(remote, stubRideDao())

        // Create a ride locally with a recent timestamp
        val newTime = Instant.now()
        val localRide = RideRequest(
            id = "r8",
            pickup = "Local Pickup",
            dropoff = "Local Dropoff",
            proposedFare = 10.0,
            status = "ACCEPTED",
            createdAt = newTime,
            updatedAt = newTime,
            version = 5,
        )
        repository.createRideRequest(localRide)

        // Remote sends an older version
        val oldTime = Instant.now().minusSeconds(3600)
        val remoteRide = localRide.copy(
            status = "REQUESTED",
            proposedFare = 5.0,
            version = 1,
            updatedAt = oldTime,
        )
        remote.emitRideChange(remoteRide)
        // Wait for the repository's Dispatchers.Default coroutine to process the merge.
        runBlocking(Dispatchers.Default) { delay(200) }

        // Local cache should NOT be overwritten by the older remote version
        val fetched = checkNotNull(repository.getRide("r8"))
        assertEquals("ACCEPTED", fetched.status)
        assertEquals(10.0, fetched.proposedFare, 0.001)
        assertEquals(5, fetched.version)
    }

    @Test
    fun remoteRideStatusChange_propagatesToObserveRideStatus() = runTest {
        val remote = FakeRideRemoteDataSource()
        val repository = FarePayRideRepository(remote, stubRideDao())

        // Create a local ride with an older timestamp
        val oldTime = Instant.now().minusSeconds(3600)
        repository.createRideRequest(
            RideRequest(
                id = "r9",
                pickup = "Pickup",
                dropoff = "Dropoff",
                proposedFare = 10.0,
                status = "REQUESTED",
                updatedAt = oldTime,
            ),
        )

        // Remote sends a status update with a newer timestamp
        val newTime = Instant.now()
        val remoteRide = RideRequest(
            id = "r9",
            pickup = "Pickup",
            dropoff = "Dropoff",
            proposedFare = 10.0,
            status = "IN_PROGRESS",
            version = 2,
            updatedAt = newTime,
        )
        remote.emitRideChange(remoteRide)
        // Wait for the repository's Dispatchers.Default coroutine to process the merge.
        runBlocking(Dispatchers.Default) { delay(200) }

        // The observed status flow should reflect the remote change
        val observed = repository.observeRideStatus("r9").first()
        assertEquals("IN_PROGRESS", observed.status)
    }

    private class FakeRideRemoteDataSource : RideRemoteDataSource {
        var createCalls = 0
        var getCalls = 0
        var getAllCalls = 0
        var acceptCalls = 0
        var counterCalls = 0
        var updateStatusCalls = 0

        var createResult: RideRequest? = null
        var getResult: RideRequest? = null
        var getAllResult: List<RideRequest> = emptyList()
        var acceptResult: RideRequest? = null
        var counterResult: RideRequest? = null
        var updateStatusResult: RideStatus? = null

        private val _rideChanges = MutableSharedFlow<RideRequest>(replay = 1, extraBufferCapacity = 1)

        override suspend fun createRideRequest(rideRequest: RideRequest): RideRequest {
            createCalls++
            return createResult ?: rideRequest
        }

        override suspend fun getRide(rideId: String): RideRequest? {
            getCalls++
            return getResult
        }

        override suspend fun getRides(): List<RideRequest> {
            getAllCalls++
            return getAllResult
        }

        override suspend fun acceptFare(rideId: String, agreedFare: Double): RideRequest {
            acceptCalls++
            return acceptResult ?: throw IllegalStateException("No accept result set")
        }

        override suspend fun updatePendingRideFare(rideId: String, newFare: Double): RideRequest {
            return acceptResult?.copy(proposedFare = newFare) ?: throw IllegalStateException("No result set")
        }

        override suspend fun submitCounterOffer(
            rideId: String,
            counterOffer: Double,
            byRole: SessionRole,
        ): RideRequest {
            counterCalls++
            return counterResult ?: throw IllegalStateException("No counter result set")
        }

        override suspend fun updateRideStatus(rideId: String, status: String): RideStatus {
            updateStatusCalls++
            return updateStatusResult
                ?: RideStatus(rideId, status, "", 0f, "", 0.0)
        }

        override fun observeRideChanges(): Flow<RideRequest> = _rideChanges

        /** Test helper to emit a ride change through the remote changes flow. */
        suspend fun emitRideChange(ride: RideRequest) {
            _rideChanges.emit(ride)
        }
    }
}


private fun stubRideDao(): RoomRideDao = object : RoomRideDao {
    override suspend fun upsertRide(ride: com.combustiblelemonlabs.farepay.data.local.RideEntity) {}
    override suspend fun getRide(rideId: String): com.combustiblelemonlabs.farepay.data.local.RideEntity? = null
    override fun getAllRides(): Flow<List<com.combustiblelemonlabs.farepay.data.local.RideEntity>> = kotlinx.coroutines.flow.emptyFlow()
    override suspend fun deleteAllRides() {}
}
