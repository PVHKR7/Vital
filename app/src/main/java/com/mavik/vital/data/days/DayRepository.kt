package com.mavik.vital.data.days

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.mavik.vital.data.mapDistinctOnDefault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Reads and writes a single day document at users/{uid}/days/{yyyy-MM-dd}.
 * All writes use merge so a day doc only ever contains what was logged.
 *
 * With set(merge), dotted keys are literal field names, so nested fields must be
 * written as nested maps. serverTimestamp() is not allowed inside arrays, so array
 * entries use the client time (which is also the time the user entered the value).
 */
class DayRepository(
    private val firestore: FirebaseFirestore,
) {
    private fun dayRef(uid: String, dayKey: String) =
        firestore.collection("users").document(uid).collection("days").document(dayKey)

    fun observeDay(uid: String, dayKey: String): Flow<DayData?> = callbackFlow {
        val ref = dayRef(uid, dayKey)
        // Emit the offline cache immediately so Today isn't blank until the listener's first frame.
        launch(Dispatchers.IO) {
            val cached = runCatching { ref.get(Source.CACHE).await() }.getOrNull()
                ?: runCatching { ref.get(Source.DEFAULT).await() }.getOrNull()
            if (cached != null) trySend(cached)
        }
        val registration = ref.addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot)
        }
        awaitClose { registration.remove() }
    }.mapDistinctOnDefault { snap: DocumentSnapshot? ->
        snap?.takeIf { it.exists() }?.toDayData()
    }

    private suspend fun merge(uid: String, dayKey: String, fields: Map<String, Any>) {
        dayRef(uid, dayKey).set(
            mapOf("date" to dayKey, "updatedAt" to FieldValue.serverTimestamp()) + fields,
            SetOptions.merge(),
        ).await()
    }

    suspend fun setWeight(uid: String, dayKey: String, session: String, kg: Double) = merge(
        uid, dayKey,
        mapOf("weight" to mapOf(session to mapOf("kg" to kg, "at" to FieldValue.serverTimestamp()))),
    )

    suspend fun addBpReading(uid: String, dayKey: String, session: String, sys: Int, dia: Int, pulse: Int) = merge(
        uid, dayKey,
        mapOf(
            "bp" to mapOf(
                session to FieldValue.arrayUnion(
                    mapOf("sys" to sys, "dia" to dia, "pulse" to pulse, "at" to Timestamp.now()),
                ),
            ),
        ),
    )

    suspend fun setSteps(uid: String, dayKey: String, count: Int) = merge(
        uid, dayKey,
        mapOf("steps" to mapOf("count" to count, "source" to "manual", "updatedAt" to FieldValue.serverTimestamp())),
    )

    suspend fun setScreenTime(uid: String, dayKey: String, minutes: Int) = merge(
        uid, dayKey,
        mapOf("screenTime" to mapOf("minutes" to minutes, "source" to "manual", "updatedAt" to FieldValue.serverTimestamp())),
    )


    /**
     * Writes steps from Health Connect. Skips when the day already has a manual value.
     * Uses a transaction so a concurrent manual save cannot be overwritten.
     */
    suspend fun setAutoSteps(uid: String, dayKey: String, count: Int, source: String): Boolean {
        val ref = dayRef(uid, dayKey)
        return firestore.runTransaction { txn ->
            val snap = txn.get(ref)
            val existingSource = (snap.get("steps") as? Map<*, *>)?.get("source") as? String
            val existingCount = ((snap.get("steps") as? Map<*, *>)?.get("count") as? Number)?.toInt() ?: 0
            // A real manual number wins; a manual 0 is just "nothing entered", so auto may replace it.
            if (existingSource == "manual" && existingCount > 0) return@runTransaction false
            // Auto sources only ever move steps up within a day.
            if (existingCount > count) return@runTransaction false
            txn.set(
                ref,
                mapOf(
                    "date" to dayKey,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "steps" to mapOf(
                        "count" to count,
                        "source" to source,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ),
                SetOptions.merge(),
            )
            true
        }.await()
    }

    /** Writes screen time from Usage Access. Never overwrites a manual value. */
    suspend fun setScreenTimeFromUsageStats(uid: String, dayKey: String, minutes: Int): Boolean {
        val ref = dayRef(uid, dayKey)
        return firestore.runTransaction { txn ->
            val snap = txn.get(ref)
            val source = (snap.get("screenTime") as? Map<*, *>)?.get("source") as? String
            if (source == "manual") return@runTransaction false
            txn.set(
                ref,
                mapOf(
                    "date" to dayKey,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "screenTime" to mapOf(
                        "minutes" to minutes,
                        "source" to "usage_stats",
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ),
                SetOptions.merge(),
            )
            true
        }.await()
    }

    suspend fun addWater(uid: String, dayKey: String, ml: Int, at: Timestamp) = merge(
        uid, dayKey,
        mapOf(
            "water" to mapOf(
                "totalMl" to FieldValue.increment(ml.toLong()),
                "log" to FieldValue.arrayUnion(mapOf("ml" to ml, "at" to at)),
            ),
        ),
    )

    suspend fun removeWater(uid: String, dayKey: String, ml: Int, at: Timestamp) = merge(
        uid, dayKey,
        mapOf(
            "water" to mapOf(
                "totalMl" to FieldValue.increment(-ml.toLong()),
                "log" to FieldValue.arrayRemove(mapOf("ml" to ml, "at" to at)),
            ),
        ),
    )

    suspend fun setMoodEnergyStress(uid: String, dayKey: String, mood: Int?, energy: Int?, stress: Int?) {
        val fields = buildMap<String, Any> {
            if (mood != null) put("mood", mood.coerceIn(1, 5))
            if (energy != null) put("energy", energy.coerceIn(1, 5))
            if (stress != null) put("stress", stress.coerceIn(1, 5))
        }
        if (fields.isEmpty()) return
        merge(uid, dayKey, fields)
    }

    suspend fun setFood(uid: String, dayKey: String, cleanScore: Int, proteinG: Int?) {
        val food = buildMap<String, Any> {
            put("cleanScore", cleanScore.coerceIn(1, 5))
            if (proteinG != null) put("proteinG", proteinG.coerceAtLeast(0))
        }
        merge(uid, dayKey, mapOf("food" to food))
    }

    suspend fun setOutdoorMinutes(uid: String, dayKey: String, minutes: Int) = merge(
        uid, dayKey,
        mapOf("outdoorMinutes" to minutes.coerceAtLeast(0)),
    )

    suspend fun setJournal(uid: String, dayKey: String, text: String) = merge(
        uid, dayKey,
        mapOf("journal" to text),
    )

    /** Habits or medicines checkmark for one item on one day. */
    suspend fun setChecklistChecked(
        uid: String,
        dayKey: String,
        field: String,
        itemId: String,
        checked: Boolean,
    ) = merge(uid, dayKey, mapOf(field to mapOf(itemId to checked)))

    /**
     * Recent day docs for streak maths (inclusive). Sorted by date ascending.
     * Relies on the `date` field written with every merge.
     */
    fun observeDaysInRange(uid: String, start: LocalDate, end: LocalDate): Flow<List<DayData>> = callbackFlow {
        val registration = firestore.collection("users").document(uid).collection("days")
            .whereGreaterThanOrEqualTo("date", start.toString())
            .whereLessThanOrEqualTo("date", end.toString())
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.documents.orEmpty())
            }
        awaitClose { registration.remove() }
    }.mapDistinctOnDefault { docs ->
        docs.mapNotNull { it.toDayData() }.sortedBy { it.date }
    }

    /** All day docs for the user (personal single-user volume stays modest). */
    fun observeAllDays(uid: String): Flow<List<DayData>> = callbackFlow {
        val registration = firestore.collection("users").document(uid).collection("days")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.documents.orEmpty())
            }
        awaitClose { registration.remove() }
    }.mapDistinctOnDefault { docs ->
        docs.mapNotNull { it.toDayData() }.sortedBy { it.date }
    }

    suspend fun getDay(uid: String, dayKey: String): DayData? = withContext(Dispatchers.IO) {
        val snap = dayRef(uid, dayKey).get().await()
        snap.takeIf { it.exists() }?.toDayData()
    }

    suspend fun fetchAll(uid: String): List<DayData> = withContext(Dispatchers.IO) {
        firestore.collection("users").document(uid).collection("days").get().await()
            .documents.mapNotNull { it.toDayData() }.sortedBy { it.date }
    }
}
