package com.combustiblelemonlabs.farepay.data

import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.domain.repository.NegotiationRepository
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import kotlin.concurrent.Volatile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Process-lifetime session state: the active role and whether a ride/fare operation is in flight.
 *
 * This mirrors the in-memory repositories' process scope. It is not a login or an identity store.
 */
@Singleton
class SessionStateHolder @Inject constructor(
    private val rideRepository: RideRepository,
    private val negotiationRepository: NegotiationRepository,
) {

    companion object {
        @Volatile
        var instance: SessionStateHolder? = null
    }

    init {
        instance = this
    }

    private val _role = MutableStateFlow<SessionRole?>(null)
    val role: StateFlow<SessionRole?> = _role.asStateFlow()

    private val _inFlightCount = MutableStateFlow(0)
    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _busyMessage = MutableStateFlow<String?>(null)
    val busyMessage: StateFlow<String?> = _busyMessage.asStateFlow()

    fun beginOperation(message: String = "Finishing your request…") {
        _inFlightCount.update { it + 1 }
        _isBusy.value = true
        _busyMessage.value = message
    }

    fun endOperation() {
        _inFlightCount.update { it - 1 }
        _isBusy.value = _inFlightCount.value > 0
        if (_inFlightCount.value <= 0) {
            _inFlightCount.value = 0
            _busyMessage.value = null
        }
    }

    fun setRole(role: SessionRole) {
        _role.value = role
    }

    fun clear() {
        _role.value = null
        _inFlightCount.value = 0
        _isBusy.value = false
        _busyMessage.value = null
    }

    /** Clears all rides and negotiations (completed history is preserved). */
    suspend fun clearAll() {
        rideRepository?.clearRides()
        negotiationRepository?.clearNegotiations()
        clear()
    }
}