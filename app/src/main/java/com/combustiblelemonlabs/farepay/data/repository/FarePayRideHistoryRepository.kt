package com.combustiblelemonlabs.farepay.data.repository

import com.combustiblelemonlabs.farepay.domain.model.RideHistory
import com.combustiblelemonlabs.farepay.domain.repository.RideHistoryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.CopyOnWriteArrayList
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Hilt-injected implementation of [RideHistoryRepository].
 *
 * MVP implementation keeps rides in a thread-safe in-memory list.
 */
@Singleton
class FarePayRideHistoryRepository @Inject constructor() : RideHistoryRepository {

    private val _completedRides = CopyOnWriteArrayList<RideHistory>()
    private val _completedRidesFlow = MutableStateFlow<List<RideHistory>>(emptyList())

    override fun addCompletedRide(ride: RideHistory) {
        _completedRides.add(ride)
        _completedRidesFlow.value = getCompletedRides()
    }

    override fun getCompletedRides(): List<RideHistory> {
        return _completedRides.sortedByDescending { ride -> ride.completedAt.toEpochMilli() }
    }

    override fun observeCompletedRides(): StateFlow<List<RideHistory>> =
        _completedRidesFlow.asStateFlow()
}
