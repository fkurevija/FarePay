package com.combustiblelemonlabs.farepay.data

import com.combustiblelemonlabs.farepay.data.remote.DefaultSessionRemoteDataSource
import com.combustiblelemonlabs.farepay.data.remote.SessionRemoteDataSource
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.domain.model.User
import com.combustiblelemonlabs.farepay.domain.repository.NegotiationRepository
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.time.Instant

private const val TEST_DEVICE_ID = "test-device-1"

/**
 * Verifies [SessionStateHolder] persists role changes to a remote [SessionRemoteDataSource]
 * and observes remote session changes for cross-device sync.
 */
class SessionStateHolderRemoteTest {

    @Test
    fun setRole_persistsToRemote() = runTest {
        val remote = FakeSessionRemoteDataSource()
        val holder = createHolder(remote)
        holder.deviceId = TEST_DEVICE_ID

        holder.setRole(SessionRole.DRIVER)
        // Wait for the setSession coroutine on Dispatchers.Default to complete.
        runBlocking(Dispatchers.Default) { delay(100) }

        assertEquals(1, remote.setSessionCalls)
        val user = checkNotNull(remote.lastSetUser)
        assertEquals(SessionRole.DRIVER, user.role)
        assertEquals(TEST_DEVICE_ID, user.id)
    }

    @Test
    fun setRole_updatesLocalRole() = runTest {
        val remote = FakeSessionRemoteDataSource()
        val holder = createHolder(remote)
        holder.deviceId = TEST_DEVICE_ID

        holder.setRole(SessionRole.DRIVER)

        // Local role is set synchronously.
        assertEquals(SessionRole.DRIVER, holder.role.first())
    }

    @Test
    fun remoteSessionChange_updatesLocalRole() = runTest {
        val remote = FakeSessionRemoteDataSource()
        val holder = createHolder(remote)
        holder.deviceId = TEST_DEVICE_ID

        // Remote emits a role change for this device's user ID.
        remote.emitSession(User(id = TEST_DEVICE_ID, role = SessionRole.RIDER, updatedAt = Instant.now()))

        assertEquals(SessionRole.RIDER, holder.role.first())
    }

    @Test
    fun defaultRemoteDataSource_throwsOnSetSession() = runTest {
        val remote = DefaultSessionRemoteDataSource()
        val holder = createHolder(remote)
        holder.deviceId = TEST_DEVICE_ID

        holder.setRole(SessionRole.DRIVER)
        runBlocking(Dispatchers.Default) { delay(100) }

        // Local role should still update even when remote throws.
        assertEquals(SessionRole.DRIVER, holder.role.first())
    }

    private fun createHolder(remote: SessionRemoteDataSource): SessionStateHolder {
        val rideRepository = object : RideRepository {
            override suspend fun createRideRequest(rideRequest: com.combustiblelemonlabs.farepay.domain.model.RideRequest): com.combustiblelemonlabs.farepay.domain.model.RideRequest = rideRequest
            override suspend fun getRide(rideId: String): com.combustiblelemonlabs.farepay.domain.model.RideRequest? = null
            override suspend fun getRides(): List<com.combustiblelemonlabs.farepay.domain.model.RideRequest> = emptyList()
            override suspend fun clearRides() {}
            override suspend fun acceptFare(rideId: String, agreedFare: Double): com.combustiblelemonlabs.farepay.domain.model.RideRequest =
                throw UnsupportedOperationException()
            override suspend fun updatePendingRideFare(rideId: String, newFare: Double): com.combustiblelemonlabs.farepay.domain.model.RideRequest =
                throw UnsupportedOperationException()
            override suspend fun submitCounterOffer(rideId: String, counterOffer: Double, byRole: SessionRole): com.combustiblelemonlabs.farepay.domain.model.RideRequest =
                throw UnsupportedOperationException()
            override suspend fun updateRideStatus(rideId: String, status: String): com.combustiblelemonlabs.farepay.domain.model.RideStatus =
                throw UnsupportedOperationException()
            override fun observeRideStatus(rideId: String): kotlinx.coroutines.flow.StateFlow<com.combustiblelemonlabs.farepay.domain.model.RideStatus> =
                throw UnsupportedOperationException()
        }
        val negotiationRepository = object : NegotiationRepository {
            override suspend fun negotiateFare(negotiationState: com.combustiblelemonlabs.farepay.domain.model.NegotiationState): com.combustiblelemonlabs.farepay.domain.model.NegotiationState =
                throw UnsupportedOperationException()
            override suspend fun matchRide(rideId: String): com.combustiblelemonlabs.farepay.domain.model.NegotiationState =
                throw UnsupportedOperationException()
            override suspend fun clearNegotiations() {}
            override suspend fun hasNegotiations(): Boolean = false
            override fun observeNegotiationState(rideId: String): kotlinx.coroutines.flow.StateFlow<com.combustiblelemonlabs.farepay.domain.model.NegotiationState> =
                throw UnsupportedOperationException()
        }
        return SessionStateHolder(
            rideRepository = rideRepository,
            negotiationRepository = negotiationRepository,
            sessionRemoteDataSource = remote,
        )
    }

    private class FakeSessionRemoteDataSource : SessionRemoteDataSource {
        var setSessionCalls = 0
        var lastSetUser: User? = null
        private val _sessionChanges = MutableSharedFlow<User>(replay = 1, extraBufferCapacity = 1)

        override suspend fun getSession(userId: String): User? = null

        override suspend fun setSession(user: User): Unit {
            setSessionCalls++
            lastSetUser = user
        }

        override fun observeSessionChanges(userId: String): kotlinx.coroutines.flow.Flow<User> =
            _sessionChanges

        /** Test helper to emit a session change on Dispatchers.Default. */
        fun emitSession(user: User) = runBlocking(Dispatchers.Default) {
            _sessionChanges.emit(user)
            delay(50)
        }
    }
}
