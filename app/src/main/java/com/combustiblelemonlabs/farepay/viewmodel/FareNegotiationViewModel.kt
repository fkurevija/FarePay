package com.combustiblelemonlabs.farepay.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.combustiblelemonlabs.farepay.data.SessionStateHolder
import com.combustiblelemonlabs.farepay.domain.usecase.AcceptFareUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.MatchRideUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.SubmitCounterOfferUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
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
    private val sessionStateHolder: SessionStateHolder,
    private val acceptFareUseCase: AcceptFareUseCase,
    private val submitCounterOfferUseCase: SubmitCounterOfferUseCase,
    private val matchRideUseCase: MatchRideUseCase,
) : ViewModel() {

    private companion object {
        const val TAG = "FareNegotiationViewModel"
    }

    private val _uiState = MutableStateFlow(NegotiationState())
    val uiState: StateFlow<NegotiationState> = _uiState.asStateFlow()

    fun updateRideDetails(rideId: String, pickup: String, dropoff: String, proposedFare: String) {
        if ((rideId.isNotEmpty()) && (_uiState.value.rideId == rideId)) return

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
                        isLoading = true,
                        error = null,
                    )
                    sessionStateHolder.beginOperation()

                    try {
                        val agreedFare = parseFare(_uiState.value.proposedFare) ?: 0.0
                        val acceptedRide = acceptFareUseCase(rideId, agreedFare)
                        val matched = matchRideUseCase(rideId)
                        _uiState.value = _uiState.value.copy(
                            proposedFare = "%.2f".format(Locale.US, acceptedRide.proposedFare),
                            negotiationStatus = if (matched.status == "MATCHED") {
                                NegotiationStatus.Matched
                            } else {
                                NegotiationStatus.Accepted
                            },
                            isLoading = false,
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to accept fare", e)
                        _uiState.value = _uiState.value.copy(
                            negotiationStatus = NegotiationStatus.Pending,
                            isLoading = false,
                            error = "Failed to accept fare. Please try again.",
                        )
                    } finally {
                        sessionStateHolder.endOperation()
                    }
                }
            }

    fun updateCounterOffer(counterOffer: String) {
        _uiState.value = _uiState.value.copy(counterOffer = counterOffer, error = null)
    }

    fun adjustCounterOffer(delta: Double) {
        val currentState = _uiState.value
        val currentAmount = parseFare(currentState.counterOffer)
            ?: parseFare(currentState.proposedFare)
            ?: 0.0
        val newAmount = (currentAmount + delta).coerceAtLeast(0.0)
        _uiState.value = currentState.copy(
            counterOffer = "%.2f".format(Locale.US, newAmount),
            error = null,
        )
    }

    fun adjustCounterOfferPercent(percent: Int) {
        val currentState = _uiState.value
        val currentAmount = parseFare(currentState.counterOffer)
            ?: parseFare(currentState.proposedFare)
            ?: 0.0
        val newAmount = (currentAmount * (1.0 + percent / 100.0)).coerceAtLeast(0.0)
        _uiState.value = currentState.copy(
            counterOffer = "%.2f".format(Locale.US, newAmount),
            error = null,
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
        val counterAmount = parseFare(counterStr)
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
                        isLoading = true,
                        error = null,
                    )
                    sessionStateHolder.beginOperation()

                    try {
                        val updated = submitCounterOfferUseCase(rideId, counterAmount)
                        _uiState.value = _uiState.value.copy(
                            proposedFare = "%.2f".format(Locale.US, updated.proposedFare),
                            negotiationStatus = NegotiationStatus.Pending,
                            isLoading = false,
                            counterOffer = "",
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to submit counter offer", e)
                        _uiState.value = _uiState.value.copy(
                            negotiationStatus = NegotiationStatus.Pending,
                            isLoading = false,
                            error = "Failed to submit counter offer. Please try again.",
                        )
                    } finally {
                        sessionStateHolder.endOperation()
                    }
                }
            }

    fun resetNegotiation() {
        _uiState.value = NegotiationState()
    }

    private fun parseFare(raw: String): Double? =
        raw.replace("$", "").replace(",", "").trim().toDoubleOrNull()
}
