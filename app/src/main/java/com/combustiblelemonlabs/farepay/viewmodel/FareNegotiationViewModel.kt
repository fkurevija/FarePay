package com.combustiblelemonlabs.farepay.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.combustiblelemonlabs.farepay.data.SessionStateHolder
import com.combustiblelemonlabs.farepay.data.repository.TransitRateAggregatorRepository
import com.combustiblelemonlabs.farepay.domain.model.MarketRateSummary
import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.domain.model.TransitRateEstimate
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import com.combustiblelemonlabs.farepay.domain.usecase.AcceptFareUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.GetMarketRateUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.MatchRideUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.SubmitCounterOfferUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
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
    val role: SessionRole? = null,
    val rideStatus: String = "",
    val counterOfferedBy: SessionRole? = null,
    val canNegotiate: Boolean = false,
    val actionMessage: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val marketRateSummary: MarketRateSummary? = null,
    val transitEstimates: List<TransitRateEstimate> = emptyList(),
    val hasReducedIntegrity: Boolean = false,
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
    private val rideRepository: RideRepository,
    private val getMarketRateUseCase: GetMarketRateUseCase,
    private val transitAggregatorRepository: TransitRateAggregatorRepository,
) : ViewModel() {

    private companion object {
        const val TAG = "FareNegotiationViewModel"
    }

    private val _uiState = MutableStateFlow(NegotiationState())
    val uiState: StateFlow<NegotiationState> = _uiState.asStateFlow()

    fun updateRideDetails(rideId: String, pickup: String, dropoff: String, proposedFare: String) {
        if (rideId.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "Missing ride. Please start again.")
            return
        }
        if (_uiState.value.rideId == rideId) return

        _uiState.value = _uiState.value.copy(
            rideId = rideId,
            pickup = pickup,
            dropoff = dropoff,
            proposedFare = proposedFare,
            counterOffer = "",
            negotiationStatus = NegotiationStatus.Pending,
            role = sessionStateHolder.role.value,
            rideStatus = "",
            counterOfferedBy = null,
            canNegotiate = false,
            actionMessage = null,
            error = null,
        )
        refreshRideState(rideId)
    }

    fun acceptFare() {
        val rideId = _uiState.value.rideId
        if (rideId.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "Missing ride. Please start again.")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            sessionStateHolder.beginOperation()

            try {
                val ride = rideRepository.getRide(rideId)
                val role = sessionStateHolder.role.value
                if (ride == null || role == null || !canNegotiate(ride, role)) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        canNegotiate = canNegotiate(ride, role),
                        actionMessage = actionMessageFor(ride, role),
                    )
                    return@launch
                }

                val acceptedRide = acceptFareUseCase(rideId, ride.proposedFare)
                val matched = matchRideUseCase(rideId)
                _uiState.value = _uiState.value.copy(
                    proposedFare = "%.2f".format(Locale.US, acceptedRide.proposedFare),
                    rideStatus = acceptedRide.status,
                    counterOfferedBy = acceptedRide.counterOfferedBy,
                    canNegotiate = false,
                    actionMessage = actionMessageFor(acceptedRide, role),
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
            _uiState.value = _uiState.value.copy(error = "Counter offer cannot be empty.")
            return
        }
        val counterAmount = parseFare(counterStr)
        if (counterAmount == null || counterAmount <= 0.0) {
            _uiState.value = _uiState.value.copy(error = "Please enter a valid counter-offer amount greater than 0.")
            return
        }
        val rideId = _uiState.value.rideId
        if (rideId.isBlank()) {
            _uiState.value = _uiState.value.copy(error = "Missing ride. Please start again.")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            sessionStateHolder.beginOperation()

            try {
                val ride = rideRepository.getRide(rideId)
                val role = sessionStateHolder.role.value
                if (ride == null || role == null || !canNegotiate(ride, role)) {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        canNegotiate = canNegotiate(ride, role),
                        actionMessage = actionMessageFor(ride, role),
                    )
                    return@launch
                }

                val updated = submitCounterOfferUseCase(rideId, counterAmount, role)
                _uiState.value = _uiState.value.copy(
                    proposedFare = "%.2f".format(Locale.US, updated.proposedFare),
                    rideStatus = updated.status,
                    counterOfferedBy = updated.counterOfferedBy,
                    canNegotiate = canNegotiate(updated, role),
                    actionMessage = actionMessageFor(updated, role),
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
        val rideId = _uiState.value.rideId
        _uiState.value = NegotiationState(rideId = rideId)
        if (rideId.isNotEmpty()) refreshRideState(rideId)
    }

    private fun refreshRideState(rideId: String) {
        viewModelScope.launch {
            val ride = try {
                rideRepository.getRide(rideId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to load ride $rideId", e)
                null
            }
            val role = sessionStateHolder.role.value
                        val fare = ride?.let { "%.2f".format(Locale.US, it.proposedFare) }
                        val pickup = ride?.pickup ?: _uiState.value.pickup
                        val dropoff = ride?.dropoff ?: _uiState.value.dropoff

                        // Publish ride-derived state first. Negotiation availability must not be
                        // gated on the optional market/transit enrichment, which can hit the network.
                        _uiState.update {
                            it.copy(
                                role = role,
                                rideStatus = ride?.status ?: it.rideStatus,
                                counterOfferedBy = ride?.counterOfferedBy ?: it.counterOfferedBy,
                                proposedFare = fare ?: it.proposedFare,
                                pickup = pickup,
                                dropoff = dropoff,
                                canNegotiate = canNegotiate(ride, role),
                                actionMessage = actionMessageFor(ride, role),
                                negotiationStatus = negotiationStatusFor(ride?.status, it.negotiationStatus),
                            )
                        }

                        val fareVal = parseFare(fare ?: _uiState.value.proposedFare)

                        val marketSummary = try {
                            getMarketRateUseCase(pickup = pickup, dropoff = dropoff, proposedFare = fareVal)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to get market rate for negotiation", e)
                            null
                        }

                        val transitResult = try {
                            transitAggregatorRepository.getAggregatedRates(pickup = pickup, dropoff = dropoff)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to get transit rates for negotiation", e)
                            null
                        }

                        _uiState.update {
                            it.copy(
                                marketRateSummary = marketSummary,
                                transitEstimates = transitResult?.estimates ?: emptyList(),
                                hasReducedIntegrity = transitResult?.hasReducedIntegrity ?: false,
                            )
                        }
        }
    }

    private fun canNegotiate(ride: RideRequest?, role: SessionRole?): Boolean {
        if (ride == null || role == null) return false
        return when (ride.status) {
            "PENDING" -> role == SessionRole.DRIVER
            "COUNTER_OFFERED" -> ride.counterOfferedBy != role
            else -> false
        }
    }

    private fun actionMessageFor(ride: RideRequest?, role: SessionRole?): String? = when {
        ride == null -> "This ride is no longer available."
        role == null -> "Choose a role to continue."
        ride.status == "PENDING" && role == SessionRole.RIDER ->
            "Waiting for a driver to respond to your request."
        ride.status == "COUNTER_OFFERED" && ride.counterOfferedBy == role ->
            if (role == SessionRole.RIDER) {
                "Counter sent. Waiting for the driver to respond."
            } else {
                "Counter sent. Waiting for the rider to respond."
            }
        ride.status == "ACCEPTED" || ride.status == "MATCHED" ||
            ride.status == "IN_PROGRESS" || ride.status == "COMPLETED" || ride.status == "CANCELLED" ->
            "This ride is no longer negotiable."
        else -> null
    }

    private fun negotiationStatusFor(rideStatus: String?, fallback: NegotiationStatus): NegotiationStatus =
        when (rideStatus) {
            "ACCEPTED" -> NegotiationStatus.Accepted
            "MATCHED" -> NegotiationStatus.Matched
            else -> fallback
        }

    private fun parseFare(raw: String): Double? =
        raw.replace("$", "").replace(",", "").trim().toDoubleOrNull()
}
