package com.combustiblelemonlabs.farepay.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.combustiblelemonlabs.farepay.data.SessionStateHolder
import com.combustiblelemonlabs.farepay.data.repository.TransitRateAggregatorRepository
import com.combustiblelemonlabs.farepay.domain.model.MarketRateSummary
import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.TransitRateEstimate
import com.combustiblelemonlabs.farepay.domain.usecase.CreateRideRequestUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.GetLocationAutocompleteUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.GetMarketRateUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

data class RideRequestState(
    val pickup: String = "",
    val dropoff: String = "",
    val proposedFare: String = "",
    val rideId: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
    /** One-shot: set to the created ride id after a successful request so the screen can navigate with it. */
    val createdRideId: String? = null,
    val pickupSuggestions: List<String> = emptyList(),
    val dropoffSuggestions: List<String> = emptyList(),
    val isSearchingPickup: Boolean = false,
    val isSearchingDropoff: Boolean = false,
    val marketRateSummary: MarketRateSummary? = null,
    val isCheckingMarketRate: Boolean = false,
    val showMarketRateDialog: Boolean = false,
    val transitEstimates: List<TransitRateEstimate> = emptyList(),
    val hasReducedIntegrity: Boolean = false,
)

@HiltViewModel
class RideRequestViewModel @Inject constructor(
    private val sessionStateHolder: SessionStateHolder,
    private val createRideRequestUseCase: CreateRideRequestUseCase,
    private val getMarketRateUseCase: GetMarketRateUseCase,
    private val transitAggregatorRepository: TransitRateAggregatorRepository,
    private val getLocationAutocompleteUseCase: GetLocationAutocompleteUseCase? = null,
) : ViewModel() {

    private companion object {
        const val TAG = "RideRequestViewModel"
    }

    private val _uiState = MutableStateFlow(RideRequestState())
    val uiState: StateFlow<RideRequestState> = _uiState.asStateFlow()

    private var pickupJob: Job? = null
    private var dropoffJob: Job? = null

    fun updatePickup(pickup: String) {
        _uiState.value = _uiState.value.copy(pickup = pickup, error = null)
        searchPickupSuggestions(pickup)
    }

    fun selectPickupSuggestion(suggestion: String) {
        pickupJob?.cancel()
        _uiState.value = _uiState.value.copy(
            pickup = suggestion,
            pickupSuggestions = emptyList(),
            isSearchingPickup = false,
            error = null,
        )
    }

    fun updateDropoff(dropoff: String) {
        _uiState.value = _uiState.value.copy(dropoff = dropoff, error = null)
        searchDropoffSuggestions(dropoff)
    }

    fun selectDropoffSuggestion(suggestion: String) {
        dropoffJob?.cancel()
        _uiState.value = _uiState.value.copy(
            dropoff = suggestion,
            dropoffSuggestions = emptyList(),
            isSearchingDropoff = false,
            error = null,
        )
    }

    private fun searchPickupSuggestions(query: String) {
        pickupJob?.cancel()
        val trimmed = query.trim()
        if ((trimmed.length < 2) || (getLocationAutocompleteUseCase == null)) {
            _uiState.value = _uiState.value.copy(
                pickupSuggestions = emptyList(),
                isSearchingPickup = false,
            )
            return
        }

        pickupJob = viewModelScope.launch {
            delay(300.milliseconds)
            _uiState.value = _uiState.value.copy(isSearchingPickup = true)
            try {
                val suggestions = getLocationAutocompleteUseCase(trimmed)
                _uiState.value = _uiState.value.copy(
                    pickupSuggestions = suggestions,
                    isSearchingPickup = false,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to fetch pickup suggestions", e)
                _uiState.value = _uiState.value.copy(
                    pickupSuggestions = emptyList(),
                    isSearchingPickup = false,
                )
            }
        }
    }

    private fun searchDropoffSuggestions(query: String) {
        dropoffJob?.cancel()
        val trimmed = query.trim()
        if ((trimmed.length < 2) || (getLocationAutocompleteUseCase == null)) {
            _uiState.value = _uiState.value.copy(
                dropoffSuggestions = emptyList(),
                isSearchingDropoff = false,
            )
            return
        }

        dropoffJob = viewModelScope.launch {
            delay(300.milliseconds)
            _uiState.value = _uiState.value.copy(isSearchingDropoff = true)
            try {
                val suggestions = getLocationAutocompleteUseCase(trimmed)
                _uiState.value = _uiState.value.copy(
                    dropoffSuggestions = suggestions,
                    isSearchingDropoff = false,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to fetch dropoff suggestions", e)
                _uiState.value = _uiState.value.copy(
                    dropoffSuggestions = emptyList(),
                    isSearchingDropoff = false,
                )
            }
        }
    }

    fun updateProposedFare(proposedFare: String) {
        _uiState.value = _uiState.value.copy(proposedFare = proposedFare, error = null)
    }

    fun checkMarketRate() {
        val pickup = _uiState.value.pickup.trim()
        val dropoff = _uiState.value.dropoff.trim()
        if (pickup.isEmpty() || dropoff.isEmpty()) {
            _uiState.value = _uiState.value.copy(
                error = "Please enter both pickup and dropoff locations to check market rates."
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isCheckingMarketRate = true, error = null)
            try {
                val fareDouble = _uiState.value.proposedFare.trim().toDoubleOrNull()

                val summary = getMarketRateUseCase(
                    pickup = pickup,
                    dropoff = dropoff,
                    proposedFare = fareDouble,
                )

                val transitResult = transitAggregatorRepository.getAggregatedRates(
                    pickup = pickup,
                    dropoff = dropoff,
                )

                _uiState.value = _uiState.value.copy(
                    isCheckingMarketRate = false,
                    marketRateSummary = summary,
                    transitEstimates = transitResult.estimates,
                    hasReducedIntegrity = transitResult.hasReducedIntegrity,
                    showMarketRateDialog = true,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to compute market rate", e)
                _uiState.value = _uiState.value.copy(
                    isCheckingMarketRate = false,
                    error = "Failed to fetch market rates. Please try again.",
                )
            }
        }
    }

    fun dismissMarketRateDialog() {
        _uiState.value = _uiState.value.copy(showMarketRateDialog = false)
    }

    fun applyMarketRateFare() {
        val summary = _uiState.value.marketRateSummary ?: return
        val formattedFare = "%.2f".format(Locale.US, summary.averageFare)
        _uiState.value = _uiState.value.copy(
            proposedFare = formattedFare,
            showMarketRateDialog = false,
            error = null,
        )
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
            sessionStateHolder.beginOperation()
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)

            try {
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
            } finally {
                sessionStateHolder.endOperation()
            }
        }
    }

    /** Clears the one-shot navigation trigger after the screen has consumed it. */
    fun clearCreatedRide() {
        _uiState.value = _uiState.value.copy(createdRideId = null)
    }
}
