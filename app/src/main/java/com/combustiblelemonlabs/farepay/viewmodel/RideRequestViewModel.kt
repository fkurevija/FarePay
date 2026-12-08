package com.combustiblelemonlabs.farepay.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.usecase.CreateRideRequestUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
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

    private companion object {
        const val TAG = "RideRequestViewModel"
    }

    private val _uiState = MutableStateFlow(RideRequestState())
    val uiState: StateFlow<RideRequestState> = _uiState.asStateFlow()

    fun updatePickup(pickup: String) {
        _uiState.value = _uiState.value.copy(pickup = pickup, error = null)
    }

    fun updateDropoff(dropoff: String) {
        _uiState.value = _uiState.value.copy(dropoff = dropoff, error = null)
    }

    fun updateProposedFare(proposedFare: String) {
        _uiState.value = _uiState.value.copy(proposedFare = proposedFare, error = null)
    }

    fun postRideRequest() {
        if (_uiState.value.isLoading) return
        val pickup = _uiState.value.pickup.trim()
        val dropoff = _uiState.value.dropoff.trim()
        val fareStr = _uiState.value.proposedFare.trim()

        if (pickup.isEmpty()) {
            _uiState.value = _uiState.value.copy(error = "Pickup location cannot be empty.")
            return
        }
        if (dropoff.isEmpty()) {
            _uiState.value = _uiState.value.copy(error = "Dropoff location cannot be empty.")
            return
        }
        val fare = fareStr.toDoubleOrNull()
        if (fare == null || fare <= 0.0) {
            _uiState.value =
                _uiState.value.copy(error = "Please enter a valid fare amount greater than 0.")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            try {
                // Generate a real id up front so the ride is stored under a usable key
                // and can be propagated to the negotiation/status screens.
                val rideId = UUID.randomUUID().toString()
                val rideRequest = RideRequest(
                    id = rideId,
                    pickup = pickup,
                    dropoff = dropoff,
                    proposedFare = fare,
                    status = "PENDING",
                )
                val createdRequest = createRideRequestUseCase(rideRequest)
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    rideId = createdRequest.id,
                    createdRideId = createdRequest.id,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to post ride request", e)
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
