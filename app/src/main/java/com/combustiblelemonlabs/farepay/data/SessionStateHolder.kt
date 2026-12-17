package com.combustiblelemonlabs.farepay.data

import android.content.Context
import com.combustiblelemonlabs.farepay.data.remote.DefaultSessionRemoteDataSource
import com.combustiblelemonlabs.farepay.data.remote.SessionRemoteDataSource
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.domain.model.User
import com.combustiblelemonlabs.farepay.domain.repository.NegotiationRepository
import com.combustiblelemonlabs.farepay.domain.repository.RideRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.concurrent.Volatile
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Process-lifetime session state: the active role and whether a ride/fare operation is in flight.
 *
 * The role is synchronized with the remote [SessionRemoteDataSource] so that switching
 * roles on one device is reflected on other devices. Uses a persistent stable device ID
 * stored in SharedPreferences to prevent orphaned node accumulation in Firebase Realtime Database.
 */
@Singleton
class SessionStateHolder @Inject constructor(
    private val rideRepository: RideRepository,
    private val negotiationRepository: NegotiationRepository,
    private val sessionRemoteDataSource: SessionRemoteDataSource = DefaultSessionRemoteDataSource(),
    @param:ApplicationContext private val context: Context? = null,
) : CoroutineScope {

    /** Stable persistent device identifier used as the user ID for cross-device session sync. */
    internal var deviceId: String = run {
        val prefs = context?.getSharedPreferences("farepay_session_prefs", Context.MODE_PRIVATE)
        val savedId = prefs?.getString("device_id", null)
        if (!savedId.isNullOrBlank()) {
            savedId
        } else {
            val newId = UUID.randomUUID().toString()
            prefs?.edit()?.putString("device_id", newId)?.apply()
            newId
        }
    }

    override val coroutineContext = Dispatchers.Default + SupervisorJob()

    companion object {
        @Volatile
        var instance: SessionStateHolder? = null
    }

    init {
        instance = this

        // Subscribe to remote session changes for cross-device role sync.
        sessionRemoteDataSource.observeSessionChanges(deviceId)
            .onEach { remoteUser ->
                _role.value = remoteUser.role
            }
            .launchIn(this)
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

    /**
     * Sets the active role locally and persists it to the remote source so other
     * devices observe the change. If the remote source is not implemented
     * ([UnsupportedOperationException]), the role is stored locally only.
     */
    fun setRole(role: SessionRole) {
        _role.value = role
        val user = User(id = deviceId, role = role)
        launch {
            try {
                sessionRemoteDataSource.setSession(user)
            } catch (e: UnsupportedOperationException) {
                // Remote not implemented; local-only state is the fallback.
            } catch (_: Exception) {
                // Ignore network errors on session sync
            }
        }
    }

    fun clear() {
        _role.value = null
        _inFlightCount.value = 0
        _isBusy.value = false
        _busyMessage.value = null
    }

    /** Clears all rides and negotiations (completed history is preserved). */
    suspend fun clearAll() {
        rideRepository.clearRides()
        negotiationRepository.clearNegotiations()
        clear()
    }
}
