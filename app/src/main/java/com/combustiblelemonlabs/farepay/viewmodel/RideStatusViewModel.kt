package com.combustiblelemonlabs.farepay.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.combustiblelemonlabs.farepay.domain.usecase.GetRideUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.UpdateRideStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class RideStatusState(
    val currentStatus: RideStatus = RideStatus.Requested,
    val pickup: String = "",
    val dropoff: String = "",
    val agreedFare: String = "",
    val driverName: String = "",
    val driverRating: Float = 0.0f,
    val riderName: String = "",
    val vehicleInfo: String = "",
)

enum class RideStatus {
    Requested,
    Accepted,
    InProgress,
    Completed
}

@HiltViewModel
class RideStatusViewModel @Inject constructor(
    private val updateRideStatusUseCase: UpdateRideStatusUseCase,
    private val getRideUseCase: GetRideUseCase,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(RideStatusState())
    val uiState: StateFlow<RideStatusState> = _uiState.asStateFlow()

    fun initializeRide(
        pickup: String,
        dropoff: String,
        agreedFare: String,
        driverName: String = "Driver",
        driverRating: Float = 4.8f,
        riderName: String = "Rider",
        vehicleInfo: String = ""
    ) {
        _uiState.value = _uiState.value.copy(
            currentStatus = RideStatus.Requested,
            pickup = pickup,
            dropoff = dropoff,
            agreedFare = agreedFare,
            driverName = driverName,
            driverRating = driverRating,
            riderName = riderName,
            vehicleInfo = vehicleInfo,
        )
    }

    fun acceptRide() {
        viewModelScope.launch {
            if (_uiState.value.currentStatus == RideStatus.Requested) {
                _uiState.value = _uiState.value.copy(currentStatus = RideStatus.Accepted)
                try {
                    val rideId = savedStateHandle.get<String>("rideId") ?: "unknown_ride"
                    updateRideStatusUseCase(rideId, "ACCEPTED")
                } catch (e: Exception) {
                    // Rollback status on error
                    _uiState.value = _uiState.value.copy(currentStatus = RideStatus.Requested)
                }
            }
        }
    }

    fun startRide() {
        viewModelScope.launch {
            if (_uiState.value.currentStatus == RideStatus.Accepted) {
                _uiState.value = _uiState.value.copy(currentStatus = RideStatus.InProgress)
                try {
                    val rideId = savedStateHandle.get<String>("rideId") ?: "unknown_ride"
                    updateRideStatusUseCase(rideId, "IN_PROGRESS")
                } catch (e: Exception) {
                    // Rollback status on error
                    _uiState.value = _uiState.value.copy(currentStatus = RideStatus.Accepted)
                }
            }
        }
    }

    fun completeRide() {
        viewModelScope.launch {
            if (_uiState.value.currentStatus == RideStatus.InProgress) {
                _uiState.value = _uiState.value.copy(currentStatus = RideStatus.Completed)
                try {
                    val rideId = savedStateHandle.get<String>("rideId") ?: "unknown_ride"
                    updateRideStatusUseCase(rideId, "COMPLETED")
                } catch (e: Exception) {
                    // Rollback status on error
                    _uiState.value = _uiState.value.copy(currentStatus = RideStatus.InProgress)
                }
            }
        }
    }

    fun resetRide() {
        _uiState.value = RideStatusState()
    }
}
