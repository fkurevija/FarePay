package com.combustiblelemonlabs.farepay.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.combustiblelemonlabs.farepay.data.SessionStateHolder
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.domain.repository.NegotiationRepository
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import com.combustiblelemonlabs.farepay.domain.usecase.ClearSessionDataUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RoleSelectionViewModel @Inject constructor(
    private val sessionStateHolder: SessionStateHolder,
    private val clearSessionData: ClearSessionDataUseCase,
    private val rideRepository: RideRepository,
    private val negotiationRepository: NegotiationRepository,
) : ViewModel() {

    data class UiState(
        val role: SessionRole? = null,
        val isBusy: Boolean = false,
        val busyMessage: String? = null,
        val pendingRole: SessionRole? = null,
        val showSwitchDialog: Boolean = false,
        val error: String? = null,
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _roleEntered = MutableSharedFlow<SessionRole>(extraBufferCapacity = 1)
    val roleEntered: SharedFlow<SessionRole> = _roleEntered.asSharedFlow()

    init {
        viewModelScope.launch {
            sessionStateHolder.role.collect { role ->
                _uiState.update { it.copy(role = role) }
            }
        }
        viewModelScope.launch {
            sessionStateHolder.isBusy.collect { isBusy ->
                _uiState.update { currentState ->
                    currentState.copy(
                        isBusy = isBusy,
                        busyMessage = if (isBusy) sessionStateHolder.busyMessage.value else null,
                    )
                }
            }
        }
    }

    fun onRoleSelected(role: SessionRole) {
        val currentState = _uiState.value
        if (currentState.isBusy) {
            _uiState.update { it.copy(busyMessage = "Finishing your request…") }
            return
        }
        if (role == currentState.role) {
            viewModelScope.launch { _roleEntered.emit(role) }
            return
        }
        viewModelScope.launch {
            if (hasSessionData()) {
                _uiState.update {
                    it.copy(pendingRole = role, showSwitchDialog = true, error = null)
                }
            } else {
                sessionStateHolder.setRole(role)
                _roleEntered.emit(role)
            }
        }
    }

    fun confirmSwitch() {
        val role = _uiState.value.pendingRole ?: return
        viewModelScope.launch {
            _uiState.update {
                it.copy(isBusy = true, busyMessage = "Clearing your rides…", error = null)
            }
            try {
                clearSessionData()
                sessionStateHolder.setRole(role)
                _uiState.update {
                    it.copy(
                        pendingRole = null,
                        showSwitchDialog = false,
                        isBusy = false,
                        busyMessage = null,
                    )
                }
                _roleEntered.emit(role)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        busyMessage = null,
                        showSwitchDialog = true,
                        error = "Could not switch role. Please try again.",
                    )
                }
            }
        }
    }

    fun dismissSwitch() {
        _uiState.update { it.copy(pendingRole = null, showSwitchDialog = false, error = null) }
    }

    private suspend fun hasSessionData(): Boolean =
        rideRepository.getRides().isNotEmpty() || negotiationRepository.hasNegotiations()
}