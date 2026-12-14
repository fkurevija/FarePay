package com.combustiblelemonlabs.farepay.data.remote

/**
 * Listener for cross-device ride sync state changes.
 *
 * Implementations can observe when sync operations start, complete successfully,
 * or fail, allowing UI components to show sync status indicators or retry
 * mechanisms.
 */
interface RideSyncListener {

    /** Called when a sync operation begins. */
    fun onSyncStarted()

    /** Called when a sync operation completes successfully. */
    fun onSyncCompleted(syncedRideCount: Int)

    /** Called when a sync operation fails. */
    fun onSyncError(throwable: Throwable)
}
