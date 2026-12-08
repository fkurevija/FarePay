package com.combustiblelemonlabs.farepay.domain.repository

import com.combustiblelemonlabs.farepay.domain.model.RideHistory
import kotlinx.coroutines.flow.StateFlow

/**
 * Repository interface for storing and retrieving completed ride history entries.
 */
interface RideHistoryRepository {

    /**
     * Adds a completed ride to the history.
     *
     * @param ride the completed ride to store
     */
    fun addCompletedRide(ride: RideHistory)

    /**
     * Returns all completed rides, ordered newest first.
     */
    fun getCompletedRides(): List<RideHistory>

    /**
     * Observes completed rides ordered newest first.
     */
    fun observeCompletedRides(): StateFlow<List<RideHistory>>
}
