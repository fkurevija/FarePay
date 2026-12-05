package com.combustiblelemonlabs.farepay.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.usecase.CreateRideRequestUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class RideRequestState(
    val pickup: String = "",
    val dropoff: String = "",
    val proposedFare: String = "",
    val rideId: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    /** One-shot: set to the created ride id after a successful request so the screen can navigate with it. */
    val createdRideId: String? = null,
)

@HiltViewModel
class RideRequestViewModel @Inject constructor(
    private val createRideRequestUseCase: CreateRideRequestUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RideRequestState())
    val uiState: StateFlow<RideRequestState> = _uiState.asStateFlow()

    fun updatePickup(pickup: String) {
        _uiState.value = _uiState.value.copy(pickup = pickup)
    }

    fun updateDropoff(dropoff: String) {
        _uiState.value = _uiState.value.copy(dropoff = dropoff)
    }

    fun updateProposedFare(proposedFare: String) {
        _uiState.value = _uiState.value.copy(proposedFare = proposedFare)
    }

    fun postRideRequest() {
        if (_uiState.value.isLoading) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            try {
                // Generate a real id up front so the ride is stored under a usable key
                // and can be propagated to the negotiation/status screens.
                val rideId = UUID.randomUUID().toString()
                val rideRequest = RideRequest(
                    id = rideId,
                    pickup = _uiState.value.pickup,
                    dropoff = _uiState.value.dropoff,
                    proposedFare = _uiState.value.proposedFare.toDoubleOrNull() ?: 0.0,
                    status = "PENDING",
                )
                val createdRequest = createRideRequestUseCase(rideRequest)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    rideId = createdRequest.id,
                    createdRideId = createdRequest.id,
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    error = "Failed to post ride request. Please try again.",
                )
            }
        }
    }

    /** Clears the one-shot navigation trigger after the screen has consumed it. */
    fun clearCreatedRide() {
        _uiState.value = _uiState.value.copy(createdRideId = null)
    }
}
