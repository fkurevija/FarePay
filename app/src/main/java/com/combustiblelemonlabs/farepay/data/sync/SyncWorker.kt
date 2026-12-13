package com.combustiblelemonlabs.farepay.data.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.combustiblelemonlabs.farepay.data.local.AppDatabase
import com.combustiblelemonlabs.farepay.data.local.RideEntity
import com.combustiblelemonlabs.farepay.data.local.toDomain
import com.combustiblelemonlabs.farepay.data.local.toEntity
import com.combustiblelemonlabs.farepay.data.remote.FirebaseRideRemoteDataSource
import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * WorkManager worker that syncs pending local rides to Firebase when connectivity returns.
 *
 * Reads all rides from Room and pushes them to the remote source. Uses idempotency keys
 * to avoid duplicate ride creation on reconnect.
 */
class SyncWorker(
    context: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(context, workerParams), CoroutineScope {

    override val coroutineContext = Dispatchers.Default

    override suspend fun doWork(): Result {
        val database = AppDatabase.getInstance(applicationContext)
        val rideDao = database.rideDao()

        // Get all cached rides.
        val cachedRides = rideDao.getAllRides().first()

        val remoteSource = FirebaseRideRemoteDataSource()

        for (entity in cachedRides) {
            val ride = entity.toDomain()

            try {
                // Attempt to push to remote.
                remoteSource.createRideRequest(ride)
                // Mark as synced by re-persisting (Firebase setValue overwrites by key, idempotent).
                withContext(Dispatchers.Default) {
                    rideDao.upsertRide(ride.toEntity(entity.idempotencyKey))
                }
            } catch (e: Exception) {
                // Remote still unavailable; will retry on next worker run.
                return ListenableWorker.Result.failure()
            }
        }

        return ListenableWorker.Result.success()
    }

    companion object {
        fun enqueue(context: Context) {
            val workRequest = OneTimeWorkRequest.Builder(SyncWorker::class.java).build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork("farepay_sync", ExistingWorkPolicy.KEEP, workRequest)
        }
    }
}
