package com.combustiblelemonlabs.farepay.data.remote

import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.domain.model.User
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Port for remote session/role data operations.
 *
 * This is the seam through which session role changes travel between devices.
 * When a user switches roles on one device, the change is written here and
 * observed by other devices via [observeSessionChanges].
 */
interface SessionRemoteDataSource {

    /**
     * Gets the current user session from the remote source.
     *
     * @param userId the user/device ID
     * @return the current [User] if one exists, otherwise null
     */
    suspend fun getSession(userId: String): User?

    /**
     * Updates the user's role in the remote source.
     *
     * @param user the [User] with the new role to persist
     */
    suspend fun setSession(user: User): Unit

    /**
     * Observes session changes from the remote source. Emits a [User] whenever
     * the role is updated on another device, enabling cross-device role sync.
     */
    fun observeSessionChanges(userId: String): Flow<User>
}

/**
 * Default [SessionRemoteDataSource] that is not yet connected to a backend.
 *
 * Every method throws [UnsupportedOperationException] so that callers can fall
 * back to local-only behavior until a real backend is implemented.
 */
class DefaultSessionRemoteDataSource @Inject constructor() : SessionRemoteDataSource {

    override suspend fun getSession(userId: String): User? =
        throw UnsupportedOperationException("Remote session source not yet implemented")

    override suspend fun setSession(user: User): Unit =
        throw UnsupportedOperationException("Remote session source not yet implemented")

    override fun observeSessionChanges(userId: String): Flow<User> =
        kotlinx.coroutines.flow.emptyFlow()
}
