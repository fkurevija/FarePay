package com.combustiblelemonlabs.farepay.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.combustiblelemonlabs.farepay.domain.usecase.AcceptFareUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.MatchRideUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.SubmitCounterOfferUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NegotiationState(
    val pickup: String = "",
    val dropoff: String = "",
    val proposedFare: String = "",
    val counterOffer: String = "",
    val negotiationStatus: NegotiationStatus = NegotiationStatus.Pending,
    val isLoading: Boolean = false,
    val error: String? = null,
)

enum class NegotiationStatus {
    Pending,
    Accepted,
    Rejected,
    Matched
}

@HiltViewModel
class FareNegotiationViewModel @Inject constructor(
    private val acceptFareUseCase: AcceptFareUseCase,
    private val submitCounterOfferUseCase: SubmitCounterOfferUseCase,
    private val matchRideUseCase: MatchRideUseCase,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val _uiState = MutableStateFlow(NegotiationState())
    val uiState: StateFlow<NegotiationState> = _uiState.asStateFlow()

    fun updateRideDetails(pickup: String, dropoff: String, proposedFare: String) {
        _uiState.value = _uiState.value.copy(
            pickup = pickup,
            dropoff = dropoff,
            proposedFare = proposedFare
        )
    }

    fun acceptFare() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                negotiationStatus = NegotiationStatus.Accepted,
                isLoading = true,
                error = null
            )

            try {
                val agreedFare = _uiState.value.proposedFare.toDoubleOrNull() ?: 0.0
                // Use a placeholder rideId from SavedStateHandle if available
                val rideId = savedStateHandle.get<String>("rideId") ?: "unknown_ride"
                acceptFareUseCase(rideId, agreedFare)
                _uiState.value = _uiState.value.copy(
                    negotiationStatus = NegotiationStatus.Matched,
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    negotiationStatus = NegotiationStatus.Rejected,
                    isLoading = false,
                    error = "Failed to accept fare. Please try again."
                )
            }
        }
    }

    fun updateCounterOffer(counterOffer: String) {
        _uiState.value = _uiState.value.copy(counterOffer = counterOffer)
    }

    fun submitCounterOffer() {
        if (_uiState.value.counterOffer.isBlank()) {
            _uiState.value = _uiState.value.copy(
                error = "Counter offer cannot be empty."
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                negotiationStatus = NegotiationStatus.Rejected,
                isLoading = true,
                error = null
            )

            try {
                val counterOfferAmount = _uiState.value.counterOffer.toDoubleOrNull() ?: 0.0
                val rideId = savedStateHandle.get<String>("rideId") ?: "unknown_ride"
                submitCounterOfferUseCase(rideId, counterOfferAmount)
                _uiState.value = _uiState.value.copy(
                    negotiationStatus = NegotiationStatus.Pending,
                    isLoading = false
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    negotiationStatus = NegotiationStatus.Rejected,
                    isLoading = false,
                    error = "Failed to submit counter offer. Please try again."
                )
            }
        }
    }

    fun resetNegotiation() {
        _uiState.value = NegotiationState()
    }
}
