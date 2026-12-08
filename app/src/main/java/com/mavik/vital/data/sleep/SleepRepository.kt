package com.mavik.vital.data.sleep

import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.mavik.vital.domain.sleep.wakeDateFor
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Instant
import java.time.ZoneId

/** Snapshot of the open session plus whether it came from the local cache only. */
data class OpenSessionState(val session: SleepSession?, val fromCache: Boolean)

/**
 * users/{uid}/sleep — one doc per session. Writes are applied to the local cache
 * immediately (offline persistence), so callers never block on the server.
 */
class SleepRepository(
    private val firestore: FirebaseFirestore,
) {
    private fun sleepCol(uid: String) =
        firestore.collection("users").document(uid).collection("sleep")

    fun newSessionId(uid: String): String = sleepCol(uid).document().id

    fun observeOpenSession(uid: String): Flow<OpenSessionState> = callbackFlow {
        val registration = sleepCol(uid)
            .whereEqualTo("end", null)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                val open = snapshot.documents.mapNotNull { it.toSleepSession() }.maxByOrNull { it.start }
                trySend(OpenSessionState(open, snapshot.metadata.isFromCache))
            }
        awaitClose { registration.remove() }
    }

    fun observeSessionsWakingOn(uid: String, dayKey: String): Flow<List<SleepSession>> = callbackFlow {
        val registration = sleepCol(uid)
            .whereEqualTo("wakeDate", dayKey)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.documents?.mapNotNull { it.toSleepSession() }?.sortedBy { it.start }.orEmpty())
            }
        awaitClose { registration.remove() }
    }

    /** Finished sessions whose wakeDate is in [[startKey], [endKey]] inclusive. */
    fun observeSessionsWakingBetween(uid: String, startKey: String, endKey: String): Flow<List<SleepSession>> = callbackFlow {
        val registration = sleepCol(uid)
            .whereGreaterThanOrEqualTo("wakeDate", startKey)
            .whereLessThanOrEqualTo("wakeDate", endKey)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.documents?.mapNotNull { it.toSleepSession() }?.sortedBy { it.start }.orEmpty())
            }
        awaitClose { registration.remove() }
    }

    fun observeSession(uid: String, id: String): Flow<SleepSession?> = callbackFlow {
        val registration = sleepCol(uid).document(id).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot?.takeIf { it.exists() }?.toSleepSession())
        }
        awaitClose { registration.remove() }
    }

    suspend fun start(uid: String, id: String, start: Instant) = commit(
        sleepCol(uid).document(id).set(
            mapOf("start" to start.toTimestamp(), "end" to null, "wakeDate" to null, "quality" to null, "edited" to false),
        ),
    )

    suspend fun end(uid: String, id: String, end: Instant, zone: ZoneId = ZoneId.systemDefault()) = commit(
        sleepCol(uid).document(id).set(
            mapOf("end" to end.toTimestamp(), "wakeDate" to wakeDateFor(end, zone).toString()),
            SetOptions.merge(),
        ),
    )

    suspend fun setQuality(uid: String, id: String, quality: Int) = commit(
        sleepCol(uid).document(id).set(mapOf("quality" to quality), SetOptions.merge()),
    )

    /** Manual correction of a finished session (e.g. a forgotten toggle). */
    suspend fun edit(
        uid: String,
        id: String,
        start: Instant,
        end: Instant,
        quality: Int?,
        zone: ZoneId = ZoneId.systemDefault(),
    ) = commit(
        sleepCol(uid).document(id).set(
            buildMap {
                put("start", start.toTimestamp())
                put("end", end.toTimestamp())
                put("wakeDate", wakeDateFor(end, zone).toString())
                put("edited", true)
                if (quality != null) put("quality", quality)
            },
            SetOptions.merge(),
        ),
    )

    suspend fun fetchAll(uid: String): List<SleepSession> =
        sleepCol(uid).get().await()
            .documents.mapNotNull { it.toSleepSession() }
            .sortedBy { it.start }

    /** Adds a finished session the user forgot to track. */
    suspend fun addFinished(
        uid: String,
        start: Instant,
        end: Instant,
        quality: Int?,
        zone: ZoneId = ZoneId.systemDefault(),
    ) = commit(
        sleepCol(uid).document().set(
            mapOf(
                "start" to start.toTimestamp(),
                "end" to end.toTimestamp(),
                "wakeDate" to wakeDateFor(end, zone).toString(),
                "quality" to quality,
                "edited" to true,
            ),
        ),
    )

    /**
     * The write is already in the local cache once the task exists; waiting for the
     * server ack is best-effort so offline use (and broadcast receivers) never hang.
     */
    private suspend fun commit(task: Task<Void>) {
        withTimeoutOrNull(SERVER_ACK_WAIT_MS) { task.await() }
    }

    private companion object {
        const val SERVER_ACK_WAIT_MS = 3_000L
    }
}
