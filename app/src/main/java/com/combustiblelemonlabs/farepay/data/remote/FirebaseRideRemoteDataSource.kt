package com.combustiblelemonlabs.farepay.data.remote

import com.combustiblelemonlabs.farepay.domain.model.RideRequest
import com.combustiblelemonlabs.farepay.domain.model.RideStatus
import com.combustiblelemonlabs.farepay.domain.model.SessionRole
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
 * [RideRemoteDataSource] implementation backed by Firebase Realtime Database.
 *
 * Ride requests are stored under the "rides" node, keyed by ride id. Each ride is
 * stored as a flat map of primitive values so Firebase can serialize it without
 * custom type adapters.
 *
 * Requires [com.google.gms.google-services] plugin and a valid
 * `google-services.json` (see [app/google-services.json]).
 */
class FirebaseRideRemoteDataSource @Inject constructor() : RideRemoteDataSource {

    private val database: FirebaseDatabase? by lazy {
        try {
            FirebaseDatabase.getInstance()
        } catch (e: Exception) {
            null
        }
    }
    private val ridesRef by lazy { database?.getReference("rides") }

    override suspend fun createRideRequest(rideRequest: RideRequest): RideRequest =
        withContext(Dispatchers.IO) {
            val ref = ridesRef ?: throw IllegalStateException("FirebaseDatabase not initialized")
            val now = Instant.now()
            val rideWithId = if (rideRequest.id.isBlank()) {
                val key = ref.push().key
                rideRequest.copy(id = key ?: rideRequest.id, version = 1, updatedAt = now)
            } else {
                rideRequest.copy(version = rideRequest.version + 1, updatedAt = now)
            }
            Tasks.await(ref.child(rideWithId.id).setValue(rideRequestToMap(rideWithId)))
            rideWithId
        }

    override suspend fun getRide(rideId: String): RideRequest? =
        withContext(Dispatchers.IO) {
            val ref = ridesRef ?: return@withContext null
            val snapshot = Tasks.await(ref.child(rideId).get())
            (snapshot.value as? Map<String, Any?>)?.let { mapToRideRequest(it) }
        }

    override suspend fun getRides(): List<RideRequest> =
        withContext(Dispatchers.IO) {
            val ref = ridesRef ?: return@withContext emptyList()
            val snapshot = Tasks.await(ref.get())
            snapshot.children.mapNotNull {
                (it.value as? Map<String, Any?>)?.let { mapToRideRequest(it) }
            }
        }

    override suspend fun acceptFare(rideId: String, agreedFare: Double): RideRequest =
        withContext(Dispatchers.IO) {
            val ref = ridesRef ?: throw IllegalStateException("FirebaseDatabase not initialized")
            val ride = getRide(rideId) ?: throw IllegalStateException("Ride not found: $rideId")
            val now = Instant.now()
            val updated = ride.copy(
                status = "ACCEPTED",
                proposedFare = agreedFare,
                version = ride.version + 1,
                updatedAt = now,
            )
            Tasks.await(ref.child(rideId).setValue(rideRequestToMap(updated)))
            updated
        }

    override suspend fun updatePendingRideFare(rideId: String, newFare: Double): RideRequest =
        withContext(Dispatchers.IO) {
            val ref = ridesRef ?: throw IllegalStateException("FirebaseDatabase not initialized")
            val ride = getRide(rideId) ?: throw IllegalStateException("Ride not found: $rideId")
            if (!ride.status.equals("PENDING", ignoreCase = true)) {
                throw IllegalStateException("Cannot edit fare for ride with status: ${ride.status}")
            }
            val now = Instant.now()
            val updated = ride.copy(
                proposedFare = newFare,
                version = ride.version + 1,
                updatedAt = now,
            )
            Tasks.await(ref.child(rideId).setValue(rideRequestToMap(updated)))
            updated
        }

    override suspend fun submitCounterOffer(
        rideId: String,
        counterOffer: Double,
        byRole: SessionRole,
    ): RideRequest =
        withContext(Dispatchers.IO) {
            val ref = ridesRef ?: throw IllegalStateException("FirebaseDatabase not initialized")
            val ride = getRide(rideId) ?: throw IllegalStateException("Ride not found: $rideId")
            val now = Instant.now()
            val updated = ride.copy(
                status = "COUNTER_OFFERED",
                proposedFare = counterOffer,
                counterOfferedBy = byRole,
                version = ride.version + 1,
                updatedAt = now,
            )
            Tasks.await(ref.child(rideId).setValue(rideRequestToMap(updated)))
            updated
        }

    override suspend fun updateRideStatus(rideId: String, status: String): RideStatus =
        withContext(Dispatchers.IO) {
            val ref = ridesRef ?: throw IllegalStateException("FirebaseDatabase not initialized")
            val ride = getRide(rideId) ?: throw IllegalStateException("Ride not found: $rideId")
            val now = Instant.now()
            val updated = ride.copy(
                status = status,
                version = ride.version + 1,
                updatedAt = now,
            )
            Tasks.await(ref.child(rideId).setValue(rideRequestToMap(updated)))
            val rideStatus = RideStatus(
                rideId = rideId,
                status = status,
                driverName = "Driver Alex",
                driverRating = 4.8f,
                vehicleInfo = "Toyota Camry · ABC-1234",
                agreedFare = updated.proposedFare,
            )
            rideStatus
        }

    override fun observeRideChanges(): Flow<RideRequest> = callbackFlow {
        val ref = ridesRef
        if (ref == null) {
            delay(Long.MAX_VALUE)
            return@callbackFlow
        }
        val listener = object : ChildEventListener {
            override fun onChildAdded(snapshot: DataSnapshot, previousChildName: String?) {
                (snapshot.value as? Map<String, Any?>)?.let { map ->
                    trySend(mapToRideRequest(map))
                }
            }

            override fun onChildChanged(snapshot: DataSnapshot, previousChildName: String?) {
                (snapshot.value as? Map<String, Any?>)?.let { map ->
                    trySend(mapToRideRequest(map))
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

    private fun rideRequestToMap(ride: RideRequest): Map<String, Any?> =
        mapOf(
            "id" to ride.id,
            "pickup" to ride.pickup,
            "dropoff" to ride.dropoff,
            "proposedFare" to ride.proposedFare,
            "status" to ride.status,
            "createdAt" to ride.createdAt.toEpochMilli(),
            "counterOfferedBy" to ride.counterOfferedBy?.name,
            "version" to ride.version,
            "updatedAt" to ride.updatedAt.toEpochMilli(),
        )

    private fun mapToRideRequest(map: Map<String, Any?>): RideRequest {
        val createdAtMillis = (map["createdAt"] as? Number)?.toLong() ?: Instant.now().toEpochMilli()
        val updatedAtMillis = (map["updatedAt"] as? Number)?.toLong() ?: createdAtMillis
        val version = (map["version"] as? Number)?.toInt() ?: 0
        return RideRequest(
            id = map["id"] as? String ?: "",
            pickup = map["pickup"] as? String ?: "",
            dropoff = map["dropoff"] as? String ?: "",
            proposedFare = (map["proposedFare"] as? Number)?.toDouble() ?: 0.0,
            status = map["status"] as? String ?: "PENDING",
            createdAt = Instant.ofEpochMilli(createdAtMillis),
            counterOfferedBy = (map["counterOfferedBy"] as? String)?.let { SessionRole.valueOf(it) },
            version = version,
            updatedAt = Instant.ofEpochMilli(updatedAtMillis),
        )
    }
}
