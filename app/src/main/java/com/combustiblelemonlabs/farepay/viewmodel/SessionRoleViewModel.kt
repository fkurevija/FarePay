package com.combustiblelemonlabs.farepay.viewmodel

import androidx.lifecycle.ViewModel
import com.combustiblelemonlabs.farepay.data.SessionStateHolder
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

@HiltViewModel
class SessionRoleViewModel @Inject constructor(
    sessionStateHolder: SessionStateHolder,
) : ViewModel() {
    val role: StateFlow<SessionRole?> = sessionStateHolder.role
}