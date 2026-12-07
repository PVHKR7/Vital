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

    suspend fun setWeight(uid: String, dayKey: String, session: String, kg: Double) {
        dayRef(uid, dayKey).set(
            mapOf(
                "date" to dayKey,
                "weight.$session" to mapOf("kg" to kg, "at" to FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            SetOptions.merge(),
        ).await()
    }

    suspend fun addBpReading(uid: String, dayKey: String, session: String, sys: Int, dia: Int, pulse: Int) {
        dayRef(uid, dayKey).set(
            mapOf(
                "date" to dayKey,
                "bp.$session" to FieldValue.arrayUnion(
                    mapOf("sys" to sys, "dia" to dia, "pulse" to pulse, "at" to FieldValue.serverTimestamp()),
                ),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            SetOptions.merge(),
        ).await()
    }

    suspend fun setSteps(uid: String, dayKey: String, count: Int) {
        dayRef(uid, dayKey).set(
            mapOf(
                "date" to dayKey,
                "steps" to mapOf("count" to count, "source" to "manual", "updatedAt" to FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            SetOptions.merge(),
        ).await()
    }

    suspend fun setScreenTime(uid: String, dayKey: String, minutes: Int) {
        dayRef(uid, dayKey).set(
            mapOf(
                "date" to dayKey,
                "screenTime" to mapOf("minutes" to minutes, "source" to "manual", "updatedAt" to FieldValue.serverTimestamp()),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            SetOptions.merge(),
        ).await()
    }

    suspend fun addWater(uid: String, dayKey: String, ml: Int, at: Timestamp) {
        dayRef(uid, dayKey).set(
            mapOf(
                "date" to dayKey,
                "water.totalMl" to FieldValue.increment(ml.toLong()),
                "water.log" to FieldValue.arrayUnion(mapOf("ml" to ml, "at" to at)),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            SetOptions.merge(),
        ).await()
    }

    suspend fun removeWater(uid: String, dayKey: String, ml: Int, at: Timestamp) {
        dayRef(uid, dayKey).set(
            mapOf(
                "water.totalMl" to FieldValue.increment(-ml.toLong()),
                "water.log" to FieldValue.arrayRemove(mapOf("ml" to ml, "at" to at)),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
            SetOptions.merge(),
        ).await()
    }
}
