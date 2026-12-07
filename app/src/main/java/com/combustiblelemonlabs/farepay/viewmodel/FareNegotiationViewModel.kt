package com.combustiblelemonlabs.farepay.viewmodel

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
    val rideId: String = "",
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
    Matched,
}

@HiltViewModel
class FareNegotiationViewModel @Inject constructor(
    private val acceptFareUseCase: AcceptFareUseCase,
    private val submitCounterOfferUseCase: SubmitCounterOfferUseCase,
    private val matchRideUseCase: MatchRideUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NegotiationState())
    val uiState: StateFlow<NegotiationState> = _uiState.asStateFlow()

    fun updateRideDetails(rideId: String, pickup: String, dropoff: String, proposedFare: String) {
        _uiState.value = _uiState.value.copy(
            rideId = rideId,
            pickup = pickup,
            dropoff = dropoff,
            proposedFare = proposedFare,
            error = null,
        )
    }

    fun acceptFare() {
        val rideId = _uiState.value.rideId
        if (rideId.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "Missing ride. Please start again.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                negotiationStatus = NegotiationStatus.Accepted,
                isLoading = true,
                error = null
            )

            try {
                val agreedFare = _uiState.value.proposedFare.toDoubleOrNull() ?: 0.0
                val acceptedRide = acceptFareUseCase(rideId, agreedFare)
                // Wire the matching use case; a MATCHED result confirms the driver assignment.
                val matched = matchRideUseCase(rideId)
                _uiState.value = _uiState.value.copy(
                    proposedFare = "%.2f".format(acceptedRide.proposedFare),
                    negotiationStatus = if (matched.status == "MATCHED") NegotiationStatus.Matched else NegotiationStatus.Accepted,
                    isLoading = false
                )
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(
                    negotiationStatus = NegotiationStatus.Rejected,
                    isLoading = false,
                    error = "Failed to accept fare. Please try again."
                )
            }
        }
    }

    fun updateCounterOffer(counterOffer: String) {
        _uiState.value = _uiState.value.copy(counterOffer = counterOffer, error = null)
    }

    fun adjustCounterOffer(delta: Double) {
        val currentState = _uiState.value
        val currentAmount = currentState.counterOffer.replace("$", "").trim().toDoubleOrNull()
            ?: currentState.proposedFare.replace("$", "").trim().toDoubleOrNull()
            ?: 0.0
        val newAmount = (currentAmount + delta).coerceAtLeast(0.0)
        _uiState.value = currentState.copy(
            counterOffer = "%.2f".format(newAmount),
            error = null
        )
    }

    fun adjustCounterOfferPercent(percent: Int) {
        val currentState = _uiState.value
        val currentAmount = currentState.counterOffer.replace("$", "").trim().toDoubleOrNull()
            ?: currentState.proposedFare.replace("$", "").trim().toDoubleOrNull()
            ?: 0.0
        val newAmount = (currentAmount * (1.0 + percent / 100.0)).coerceAtLeast(0.0)
        _uiState.value = currentState.copy(
            counterOffer = "%.2f".format(newAmount),
            error = null
        )
    }

    fun submitCounterOffer() {
        val counterStr = _uiState.value.counterOffer.trim()
        if (counterStr.isEmpty()) {
            _uiState.value = _uiState.value.copy(
                error = "Counter offer cannot be empty.",
            )
            return
        }
        val counterAmount = counterStr.toDoubleOrNull()
        if (counterAmount == null || counterAmount <= 0.0) {
            _uiState.value = _uiState.value.copy(
                error = "Please enter a valid counter-offer amount greater than 0.",
            )
            return
        }
        val rideId = _uiState.value.rideId
        if (rideId.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "Missing ride. Please start again.")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                negotiationStatus = NegotiationStatus.Rejected,
                isLoading = true,
                error = null
            )

            try {
                submitCounterOfferUseCase(rideId, counterAmount)
                _uiState.value = _uiState.value.copy(
                    negotiationStatus = NegotiationStatus.Pending,
                    isLoading = false,
                    counterOffer = ""
                )
            } catch (_: Exception) {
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
