package com.combustiblelemonlabs.farepay.data.repository

import com.combustiblelemonlabs.farepay.domain.model.RideHistory
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository for storing and retrieving completed ride history entries.
 *
 * MVP implementation keeps rides in an in-memory list. Persistence can be added later
 * without changing the interface contract.
 */
@Singleton
class RideHistoryRepository @Inject constructor() {

    private val _completedRides = mutableListOf<RideHistory>()

    /**
     * Adds a completed ride to the history.
     *
     * @param ride the completed ride to store
     */
    fun addCompletedRide(ride: RideHistory) {
        _completedRides.add(ride)
    }

    /**
     * Returns all completed rides, ordered newest first.
     */
    fun getCompletedRides(): List<RideHistory> {
        return _completedRides.sortedByDescending { it.completedAt.toEpochMilli() }
    }
}
