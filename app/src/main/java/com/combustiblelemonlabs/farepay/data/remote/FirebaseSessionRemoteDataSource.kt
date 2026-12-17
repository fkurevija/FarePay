package com.combustiblelemonlabs.farepay.data.remote

import com.combustiblelemonlabs.farepay.domain.model.SessionRole
import com.combustiblelemonlabs.farepay.domain.model.User
import com.google.android.gms.tasks.Tasks
import com.google.firebase.database.ChildEventListener
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.FirebaseDatabase
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * [SessionRemoteDataSource] implementation backed by Firebase Realtime Database.
 *
 * User sessions are stored under the "users" node, keyed by user ID. Each user
 * record stores their current role and a timestamp for conflict resolution.
 *
 * Requires [com.google.gms.google-services] plugin and a valid
 * `google-services.json` (see [app/google-services.json]).
 */
class FirebaseSessionRemoteDataSource @Inject constructor() : SessionRemoteDataSource {

    private val database: FirebaseDatabase? by lazy {
        try {
            FirebaseDatabase.getInstance()
        } catch (_: Exception) {
            null
        }
    }
    private val usersRef by lazy { database?.getReference("users") }

    override suspend fun getSession(userId: String): User? =
        withContext(Dispatchers.IO) {
            val ref = usersRef ?: return@withContext null
            val snapshot = Tasks.await(ref.child(userId).get())
            (snapshot.value as? Map<String, Any?>)?.let { mapToUser(it) }
        }

    override suspend fun setSession(user: User): Unit =
        withContext(Dispatchers.IO) {
            val ref = usersRef ?: throw IllegalStateException("FirebaseDatabase not initialized")
            val now = Instant.now()
            val userWithTime = user.copy(updatedAt = now)
            Tasks.await(ref.child(user.id).setValue(userToMap(userWithTime)))
        }

    override fun observeSessionChanges(userId: String): Flow<User> = callbackFlow {
        val ref = usersRef
        if (ref == null) {
            delay(Long.MAX_VALUE)
            return@callbackFlow
        }
        val listener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                if (snapshot.key == userId) {
                    (snapshot.value as? Map<String, Any?>)?.let { map ->
                        trySend(mapToUser(map))
                    }
                }
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {
                if (snapshot.key == userId) {
                    (snapshot.value as? Map<String, Any?>)?.let { map ->
                        trySend(mapToUser(map))
                    }
                }
            }

            override fun onChildRemoved(snapshot: DataSnapshot) {}
            override fun onChildMoved(snapshot: DataSnapshot, previousChildName: String?) {}
            override fun onCancelled(databaseError: com.google.firebase.database.DatabaseError) {}
        }
        ref.addChildEventListener(listener)
        try {
            delay(Long.MAX_VALUE)
        } finally {
            ref.removeEventListener(listener)
        }
    }

    private fun userToMap(user: User): Map<String, Any?> =
        mapOf(
            "id" to user.id,
            "role" to user.role.name,
            "updatedAt" to user.updatedAt.toEpochMilli(),
        )

    private fun mapToUser(map: Map<String, Any?>): User {
        val updatedAtMillis = (map["updatedAt"] as? Number)?.toLong() ?: Instant.now().toEpochMilli()
        val roleName = map["role"] as? String ?: SessionRole.RIDER.name
        return User(
            id = map["id"] as? String ?: "",
            role = SessionRole.valueOf(roleName),
            updatedAt = Instant.ofEpochMilli(updatedAtMillis),
        )
    }
}
