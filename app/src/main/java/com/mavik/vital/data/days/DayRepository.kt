package com.mavik.vital.data.days

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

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
        val registration = dayRef(uid, dayKey).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot?.takeIf { it.exists() }?.toDayData())
        }
        awaitClose { registration.remove() }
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
    suspend fun setStepsFromHealthConnect(uid: String, dayKey: String, count: Int): Boolean {
        val ref = dayRef(uid, dayKey)
        return firestore.runTransaction { txn ->
            val snap = txn.get(ref)
            val source = (snap.get("steps") as? Map<*, *>)?.get("source") as? String
            if (source == "manual") return@runTransaction false
            txn.set(
                ref,
                mapOf(
                    "date" to dayKey,
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "steps" to mapOf(
                        "count" to count,
                        "source" to "health_connect",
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
}
