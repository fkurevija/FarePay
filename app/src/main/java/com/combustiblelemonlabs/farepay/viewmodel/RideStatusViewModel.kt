package com.combustiblelemonlabs.farepay.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.combustiblelemonlabs.farepay.data.SessionStateHolder
import com.combustiblelemonlabs.farepay.domain.model.RideHistory
import com.combustiblelemonlabs.farepay.domain.repository.RideHistoryRepository
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import com.combustiblelemonlabs.farepay.domain.usecase.GetRideUseCase
import com.combustiblelemonlabs.farepay.domain.usecase.UpdateRideStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.Locale
import javax.inject.Inject

data class RideStatusState(
    val rideId: String = "",
    val currentStatus: RideStatus = RideStatus.Requested,
    val pickup: String = "",
    val dropoff: String = "",
    val agreedFare: String = "",
    val driverName: String = "",
    val driverRating: Float = 0.0f,
    val riderName: String = "",
    val vehicleInfo: String = "",
    val error: String? = null,
)

enum class RideStatus {
    Requested,
    Accepted,
    InProgress,
    Completed,
    Cancelled,
}

@HiltViewModel
class RideStatusViewModel @Inject constructor(
    private val sessionStateHolder: SessionStateHolder,
    private val updateRideStatusUseCase: UpdateRideStatusUseCase,
    private val getRideUseCase: GetRideUseCase,
    private val rideRepository: RideRepository,
    private val rideHistoryRepository: RideHistoryRepository,
) : ViewModel() {

    private companion object {
        const val TAG = "RideStatusViewModel"
    }

    private val _uiState = MutableStateFlow(RideStatusState())
    val uiState: StateFlow<RideStatusState> = _uiState.asStateFlow()

    fun initializeRide(
        rideId: String,
        pickup: String,
        dropoff: String,
        agreedFare: String,
    ) {
        if (rideId.isNotEmpty() && _uiState.value.rideId == rideId) return

        _uiState.value = _uiState.value.copy(
            rideId = rideId,
            currentStatus = RideStatus.Requested,
            pickup = pickup,
            dropoff = dropoff,
            agreedFare = agreedFare,
            error = null,
        )
        viewModelScope.launch {
            val ride = runCatching { getRideUseCase(rideId) }
                .onFailure { e -> if (e is CancellationException) throw e }
                .getOrNull()
            val driver = runCatching { rideRepository.getDriverProfile(rideId) }
                .onFailure { e -> if (e is CancellationException) throw e }
                .getOrNull()
            val mappedStatus = when (ride?.status?.uppercase(Locale.US)) {
                "IN_PROGRESS" -> RideStatus.InProgress
                "COMPLETED" -> RideStatus.Completed
                                "CANCELLED" -> RideStatus.Cancelled
                                "ACCEPTED" -> RideStatus.Accepted
                else -> _uiState.value.currentStatus
            }
            _uiState.value = _uiState.value.copy(
                currentStatus = mappedStatus,
                pickup = ride?.pickup ?: _uiState.value.pickup,
                dropoff = ride?.dropoff ?: _uiState.value.dropoff,
                agreedFare = ride?.let { "%.2f".format(Locale.US, it.proposedFare) }
                    ?: _uiState.value.agreedFare,
                driverName = driver?.driverName ?: _uiState.value.driverName,
                driverRating = driver?.driverRating ?: _uiState.value.driverRating,
                vehicleInfo = driver?.vehicleInfo ?: _uiState.value.vehicleInfo,
            )
        }
    }

    fun acceptRide() {
        viewModelScope.launch {
            if (_uiState.value.currentStatus == RideStatus.Requested) {
                _uiState.value = _uiState.value.copy(
                    currentStatus = RideStatus.Accepted,
                    error = null,
                )
                sessionStateHolder.beginOperation()
                                try {
                                    val rideId = _uiState.value.rideId
                                    updateRideStatusUseCase(rideId, "ACCEPTED")
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    Log.e(TAG, "Failed to accept ride", e)
                                    _uiState.value = _uiState.value.copy(
                                        currentStatus = RideStatus.Requested,
                                        error = "Failed to accept ride. Please try again.",
                                    )
                                } finally {
                                    sessionStateHolder.endOperation()
                                }
            }
        }
    }

    fun startRide() {
        viewModelScope.launch {
            if (_uiState.value.currentStatus == RideStatus.Accepted) {
                _uiState.value = _uiState.value.copy(
                    currentStatus = RideStatus.InProgress,
                    error = null,
                )
                sessionStateHolder.beginOperation()
                                try {
                                    val rideId = _uiState.value.rideId
                                    updateRideStatusUseCase(rideId, "IN_PROGRESS")
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    Log.e(TAG, "Failed to start ride", e)
                                    _uiState.value = _uiState.value.copy(
                                        currentStatus = RideStatus.Accepted,
                                        error = "Failed to start ride. Please try again.",
                                    )
                                } finally {
                                    sessionStateHolder.endOperation()
                                }
            }
        }
    }

    fun completeRide() {
        viewModelScope.launch {
            if (_uiState.value.currentStatus == RideStatus.InProgress) {
                _uiState.value = _uiState.value.copy(
                    currentStatus = RideStatus.Completed,
                    error = null,
                )
                sessionStateHolder.beginOperation()
                                try {
                                    val state = _uiState.value
                                    updateRideStatusUseCase(state.rideId, "COMPLETED")
                    val fareAmount = state.agreedFare.replace("$", "").trim().toDoubleOrNull() ?: 0.0
                    rideHistoryRepository.addCompletedRide(
                        RideHistory(
                            rideId = state.rideId,
                            pickup = state.pickup,
                            dropoff = state.dropoff,
                            agreedFare = fareAmount,
                            status = "COMPLETED",
                            completedAt = Instant.now(),
                            driverName = state.driverName.ifEmpty { "Driver" },
                            driverRating = state.driverRating,
                        )
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                                    Log.e(TAG, "Failed to complete ride", e)
                                    _uiState.value = _uiState.value.copy(
                                        currentStatus = RideStatus.InProgress,
                                        error = "Failed to complete ride. Please try again.",
                                    )
                                } finally {
                                    sessionStateHolder.endOperation()
                                }
                            }
                        }
                    }

                    fun cancelRide() {
                        viewModelScope.launch {
                            val previousStatus = _uiState.value.currentStatus
                            if (previousStatus == RideStatus.Requested || previousStatus == RideStatus.Accepted) {
                                _uiState.value = _uiState.value.copy(
                                    currentStatus = RideStatus.Cancelled,
                                    error = null,
                                )
                                sessionStateHolder.beginOperation()
                                try {
                                    updateRideStatusUseCase(_uiState.value.rideId, "CANCELLED")
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    Log.e(TAG, "Failed to cancel ride", e)
                                    _uiState.value = _uiState.value.copy(
                                        currentStatus = previousStatus,
                                        error = "Failed to cancel ride. Please try again.",
                                    )
                                } finally {
                                    sessionStateHolder.endOperation()
                                }
                            }
                        }
                    }

                    fun getTripDetailsForSharing(): String {
                        val state = _uiState.value
                        return listOf(
                            "FarePay Trip Details",
                            "------------------",
                            "Pickup: " + state.pickup.ifEmpty { "Not set" },
                            "Dropoff: " + state.dropoff.ifEmpty { "Not set" },
                            "Agreed Fare: " + state.agreedFare.ifEmpty { "Not set" },
                            "Driver: " + state.driverName.ifEmpty { "Not assigned" },
                            "Driver Rating: " + state.driverRating.toString() + " stars",
                            "Vehicle: " + state.vehicleInfo.ifEmpty { "Not available" },
                        ).joinToString(separator = "\n")
                    }
                }
