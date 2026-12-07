package com.combustiblelemonlabs.farepay.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.combustiblelemonlabs.farepay.data.repository.RideHistoryRepository
import com.combustiblelemonlabs.farepay.domain.model.RideHistory
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RideHistoryViewModel @Inject constructor(
    private val rideHistoryRepository: RideHistoryRepository,
) : ViewModel() {

    private val _rideHistory = MutableStateFlow<List<RideHistory>>(emptyList())
    val rideHistory: StateFlow<List<RideHistory>> = _rideHistory.asStateFlow()

    init {
        loadHistory()
    }

    fun loadHistory() {
        viewModelScope.launch {
            _rideHistory.value = rideHistoryRepository.getCompletedRides()
        }
    }

    fun addCompletedRide(ride: RideHistory) {
        rideHistoryRepository.addCompletedRide(ride)
        loadHistory()
    }
}
