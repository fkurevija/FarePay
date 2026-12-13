package com.combustiblelemonlabs.farepay.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * DAO for persisting ride requests in Room (offline-first cache).
 *
 * All suspending methods are safe to call from coroutines.
 */
@Dao
interface RoomRideDao {

    /** Inserts or replaces a ride entity. Uses idempotency key to avoid duplicates. */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRide(ride: RideEntity)

    /** Retrieves a ride by its ID. */
    @Query("SELECT * FROM rides WHERE id = :rideId")
    suspend fun getRide(rideId: String): RideEntity?

    /** Retrieves all rides, ordered by updatedAt descending. */
    @Query("SELECT * FROM rides ORDER BY updatedAt DESC")
    fun getAllRides(): Flow<List<RideEntity>>

    /** Deletes all rides. Used for testing and role switches. */
    @Query("DELETE FROM rides")
    suspend fun deleteAllRides()
}
