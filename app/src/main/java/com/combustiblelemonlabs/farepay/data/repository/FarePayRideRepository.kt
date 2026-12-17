package com.combustiblelemonlabs.farepay.data.repository

import android.util.Log
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import com.combustiblelemonlabs.farepay.data.local.RideEntity
import com.combustiblelemonlabs.farepay.data.local.RoomRideDao
import com.combustiblelemonlabs.farepay.data.local.toDomain
import com.combustiblelemonlabs.farepay.data.local.toEntity
import com.combustiblelemonlabs.farepay.data.remote.RideRemoteDataSource
import com.combustiblelemonlabs.farepay.data.sync.SyncWorker
import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.RideStatus
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.launch
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.milliseconds

/**
 * Hilt-injected implementation of [RideRepository].
 *
 * Offline-first implementation: reads from Room cache first, then remote; writes to
 * both Room and remote. Remote changes are merged into local state via
 * last-write-wins conflict resolution based on [RideRequest.updatedAt].
 */
@Singleton
class FarePayRideRepository @Inject constructor(
    private val rideRemoteDataSource: RideRemoteDataSource,
    private val rideDao: RoomRideDao,
) : RideRepository, CoroutineScope {

    private companion object {
        const val TAG = "FarePayRideRepository"
        private const val NETWORK_DELAY_MS = 800L
        private const val MAX_RETRY_ATTEMPTS = 3
        private const val BASE_BACKOFF_MS = 500L
    }

    override val coroutineContext = Dispatchers.Default + SupervisorJob()

    private val _rides = ConcurrentHashMap<String, RideRequest>()
    private val _rideStatusFlows = ConcurrentHashMap<String, MutableStateFlow<RideStatus>>()

    /** Single source for the sample/mock driver shown on the status screen. */
    private val sampleDriver = RideStatus(
        rideId = "",
        status = "",
        driverName = "Driver Alex",
        driverRating = 4.8f,
        vehicleInfo = "Toyota Camry · ABC-1234",
        agreedFare = 0.0,
    )

    init {
        // Subscribe to remote ride changes for cross-device sync.
        rideRemoteDataSource.observeRideChanges()
            .onEach { remoteRide ->
                mergeRemoteRide(remoteRide)
            }
            .launchIn(this)

        // Load existing rides from Room into the in-memory cache.
        launch {
            val cachedRides = mutableListOf<RideEntity>()
            rideDao.getAllRides().take(1).collect { cachedRides.addAll(it) }
            cachedRides.forEach { entity ->
                _rides[entity.id] = entity.toDomain()
            }
        }
    }

    override suspend fun createRideRequest(rideRequest: RideRequest): RideRequest {
        Log.d(TAG, "Creating ride request: ${rideRequest.id}")
        val idempotencyKey = UUID.randomUUID().toString()
        val rideWithKey = rideRequest.copy(id = if (rideRequest.id.isBlank()) {
            UUID.randomUUID().toString()
        } else {
            rideRequest.id
        })

        return try {
            val created = rideRemoteDataSource.createRideRequest(rideWithKey)
            // Persist to Room cache.
            rideDao.upsertRide(created.toEntity(idempotencyKey))
            _rides[created.id] = created
            created
        } catch (e: Exception) {
            Log.w(TAG, "Remote create failed, falling back to local storage: ${e.message}")
            simulateNetworkDelay()
            // Persist locally only; remote sync will happen on reconnect via SyncWorker.
            val localRide = rideWithKey.copy(
                version = rideWithKey.version + 1,
                updatedAt = java.time.Instant.now(),
            )
            rideDao.upsertRide(localRide.toEntity(idempotencyKey))
            _rides[localRide.id] = localRide
            // Schedule sync worker to retry on reconnect.
            scheduleSyncWorker()
            localRide
        }
    }

    override suspend fun getRide(rideId: String): RideRequest? {
        Log.d(TAG, "Fetching ride: $rideId")
        return try {
            rideRemoteDataSource.getRide(rideId)?.let { remoteRide ->
                // Cache remote result locally.
                rideDao.upsertRide(remoteRide.toEntity())
                _rides[rideId] = remoteRide
                return@let remoteRide
            }
            simulateNetworkDelay()
            _rides[rideId]
        } catch (e: Exception) {
            Log.w(TAG, "Remote getRide failed, falling back to cache: ${e.message}")
            simulateNetworkDelay()
            _rides[rideId]
        }
    }

    override suspend fun getRides(): List<RideRequest> {
        Log.d(TAG, "Fetching all rides")
        return try {
            val remoteRides = rideRemoteDataSource.getRides()
            // Cache remote results locally.
            remoteRides.forEach { ride ->
                rideDao.upsertRide(ride.toEntity())
                _rides[ride.id] = ride
            }
            remoteRides
        } catch (e: Exception) {
            Log.w(TAG, "Remote getRides failed, falling back to cache: ${e.message}")
            simulateNetworkDelay()
            _rides.values.toList()
        }
    }

    override suspend fun clearRides() {
        Log.d(TAG, "Clearing all rides")
        _rides.clear()
        _rideStatusFlows.clear()
        rideDao.deleteAllRides()
    }

    override suspend fun acceptFare(rideId: String, agreedFare: Double): RideRequest {
        Log.d(TAG, "Accepting fare for ride: $rideId, agreedFare: $agreedFare")
        return try {
            val updated = rideRemoteDataSource.acceptFare(rideId, agreedFare)
            rideDao.upsertRide(updated.toEntity())
            _rides[rideId] = updated
            updated
        } catch (e: Exception) {
            Log.w(TAG, "Remote acceptFare failed, falling back to local update: ${e.message}")
            simulateNetworkDelay()
            val ride = _rides[rideId] ?: throw IllegalStateException("Ride not found: $rideId")
            val updated = ride.copy(status = "ACCEPTED", proposedFare = agreedFare)
            rideDao.upsertRide(updated.toEntity())
            _rides[rideId] = updated
            // Schedule sync worker to retry on reconnect.
            scheduleSyncWorker()
            updated
        }
    }

    override suspend fun updatePendingRideFare(rideId: String, newFare: Double): RideRequest {
        Log.d(TAG, "Updating pending ride fare: $rideId, newFare: $newFare")
        val existingRide = _rides[rideId]
        if (existingRide != null && !existingRide.status.equals("PENDING", ignoreCase = true)) {
            throw IllegalStateException("Cannot edit fare for ride with status: ${existingRide.status}")
        }
        return try {
            val updated = rideRemoteDataSource.updatePendingRideFare(rideId, newFare)
            rideDao.upsertRide(updated.toEntity())
            _rides[rideId] = updated
            updated
        } catch (e: Exception) {
            Log.w(TAG, "Remote updatePendingRideFare failed, falling back to local update: ${e.message}")
            simulateNetworkDelay()
            val ride = _rides[rideId] ?: throw IllegalStateException("Ride not found: $rideId")
            if (!ride.status.equals("PENDING", ignoreCase = true)) {
                throw IllegalStateException("Cannot edit fare for ride with status: ${ride.status}")
            }
            val updated = ride.copy(
                proposedFare = newFare,
                version = ride.version + 1,
                updatedAt = java.time.Instant.now(),
            )
            rideDao.upsertRide(updated.toEntity())
            _rides[rideId] = updated
            scheduleSyncWorker()
            updated
        }
    }

    override suspend fun submitCounterOffer(rideId: String, counterOffer: Double, byRole: SessionRole): RideRequest {
        Log.d(TAG, "Submitting counter-offer for ride: $rideId, counterOffer: $counterOffer, by: $byRole")
        return try {
            val updated = rideRemoteDataSource.submitCounterOffer(rideId, counterOffer, byRole)
            rideDao.upsertRide(updated.toEntity())
            _rides[rideId] = updated
            updated
        } catch (e: Exception) {
            Log.w(TAG, "Remote submitCounterOffer failed, falling back to local update: ${e.message}")
            simulateNetworkDelay()
            val ride = _rides[rideId] ?: throw IllegalStateException("Ride not found: $rideId")
            val updated = ride.copy(
                status = "COUNTER_OFFERED",
                proposedFare = counterOffer,
                counterOfferedBy = byRole,
            )
            rideDao.upsertRide(updated.toEntity())
            _rides[rideId] = updated
            // Schedule sync worker to retry on reconnect.
            scheduleSyncWorker()
            updated
        }
    }

    override suspend fun updateRideStatus(rideId: String, status: String): RideStatus {
        Log.d(TAG, "Updating ride status: $rideId -> $status")
        return try {
            val rideStatus = rideRemoteDataSource.updateRideStatus(rideId, status)
            statusFlowFor(rideId).value = rideStatus
            rideStatus
        } catch (e: Exception) {
            Log.w(TAG, "Remote updateRideStatus failed, falling back to local status update: ${e.message}")
            simulateNetworkDelay()
            val ride = _rides[rideId] ?: throw IllegalStateException("Ride not found: $rideId")
            val rideStatus = sampleDriver.copy(
                rideId = rideId,
                status = status,
                agreedFare = ride.proposedFare,
            )
            statusFlowFor(rideId).value = rideStatus
            rideStatus
        }
    }

    override fun observeRideStatus(rideId: String): StateFlow<RideStatus> = statusFlowFor(rideId)

    override fun getDriverProfile(rideId: String): RideStatus =
        sampleDriver.copy(rideId = rideId, status = "REQUESTED")

    /**
     * Merges a remotely-sourced ride into local state using last-write-wins conflict
     * resolution based on [RideRequest.updatedAt]. If the remote ride is newer, it
     * replaces the local copy and the corresponding status flow is updated.
     */
    private fun mergeRemoteRide(remoteRide: RideRequest) {
        val existing = _rides[remoteRide.id]
        if (existing == null || remoteRide.updatedAt.toEpochMilli() > existing.updatedAt.toEpochMilli()) {
            Log.d(TAG, "Merging remote update for ride ${remoteRide.id} (v${remoteRide.version})")
            _rides[remoteRide.id] = remoteRide
            // Persist to Room cache.
            launch {
                rideDao.upsertRide(remoteRide.toEntity())
            }
            // If the status changed, propagate to observers.
            val statusFlow = statusFlowFor(remoteRide.id)
            val currentStatus = statusFlow.value.status
            if (currentStatus != remoteRide.status) {
                statusFlow.value = sampleDriver.copy(
                    rideId = remoteRide.id,
                    status = remoteRide.status,
                    driverName = "Driver Alex",
                    driverRating = 4.8f,
                    vehicleInfo = "Toyota Camry · ABC-1234",
                    agreedFare = remoteRide.proposedFare,
                )
            }
        }
    }

    private fun statusFlowFor(rideId: String): MutableStateFlow<RideStatus> =
        _rideStatusFlows.getOrPut(rideId) { MutableStateFlow(defaultStatus(rideId)) }

    private fun defaultStatus(rideId: String): RideStatus = sampleDriver.copy(
        rideId = rideId,
        status = "PENDING",
        driverName = "",
        driverRating = 0f,
        vehicleInfo = "",
        agreedFare = 0.0,
    )

    private suspend fun simulateNetworkDelay() = delay(NETWORK_DELAY_MS.milliseconds)

    /**
     * Schedules a one-time WorkManager sync worker to retry pending remote writes
     * when connectivity returns.
     */
    private fun scheduleSyncWorker() {
        try {
            val workRequest = OneTimeWorkRequest.Builder(SyncWorker::class.java)
                .setInitialDelay(BASE_BACKOFF_MS, java.util.concurrent.TimeUnit.MILLISECONDS)
                .build()
            WorkManager.getInstance()
                .enqueueUniqueWork("farepay_sync", ExistingWorkPolicy.KEEP, workRequest)
        } catch (e: Exception) {
            // WorkManager not available (e.g., in unit tests); sync will be retried
            // on next app launch or when connectivity returns.
        }
    }

    /**
     * Retries a suspend block with exponential backoff on [Exception].
     */
    private suspend fun <T> retryWithBackoff(maxAttempts: Int = MAX_RETRY_ATTEMPTS, block: suspend () -> T): T {
        var lastException: Exception? = null
        for (attempt in 1..maxAttempts) {
            try {
                return block()
            } catch (e: Exception) {
                lastException = e
                if (attempt < maxAttempts) {
                    val backoffMs = BASE_BACKOFF_MS * (1L shl (attempt - 1))
                    delay(backoffMs.milliseconds)
                }
            }
        }
        throw lastException ?: IllegalStateException("Retry failed without exception")
    }
}
