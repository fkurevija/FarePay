package com.combustiblelemonlabs.farepay.domain.model

import java.time.Instant

/**
 * Represents a user identity for cross-device session sync.
 *
 * @param id unique identifier for the user (e.g., device ID or Firebase Auth UID)
 * @param role the active session role (RIDER or DRIVER)
 * @param updatedAt timestamp when the role was last updated
 */
data class User(
    val id: String,
    val role: SessionRole,
    val updatedAt: Instant = Instant.now(),
)
