package com.mavik.vital.data.workouts

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class WorkoutRepository(
    private val firestore: FirebaseFirestore,
) {
    private fun col(uid: String) =
        firestore.collection("users").document(uid).collection("workouts")

    fun observeForDay(uid: String, dayKey: String): Flow<List<Workout>> = callbackFlow {
        val registration = col(uid)
            .whereEqualTo("date", dayKey)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { it.toWorkout() }
                    ?.sortedBy { it.at }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    fun observeBetween(uid: String, startKey: String, endKey: String): Flow<List<Workout>> = callbackFlow {
        val registration = col(uid)
            .whereGreaterThanOrEqualTo("date", startKey)
            .whereLessThanOrEqualTo("date", endKey)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.documents?.mapNotNull { it.toWorkout() }?.sortedBy { it.date }.orEmpty())
            }
        awaitClose { registration.remove() }
    }

    suspend fun fetchAll(uid: String): List<Workout> =
        col(uid).get().await()
            .documents.mapNotNull { it.toWorkout() }
            .sortedBy { it.date }

    suspend fun add(
        uid: String,
        dayKey: String,
        type: String,
        minutes: Int,
        effort: Int,
        note: String,
    ) {
        col(uid).document().set(
            mapOf(
                "date" to dayKey,
                "type" to type.trim().ifBlank { "Other" },
                "minutes" to minutes,
                "effort" to effort.coerceIn(1, 10),
                "note" to note.trim(),
                "at" to Timestamp.now(),
            ),
        ).await()
    }

    suspend fun update(
        uid: String,
        id: String,
        type: String,
        minutes: Int,
        effort: Int,
        note: String,
    ) {
        col(uid).document(id).set(
            mapOf(
                "type" to type.trim().ifBlank { "Other" },
                "minutes" to minutes,
                "effort" to effort.coerceIn(1, 10),
                "note" to note.trim(),
            ),
            SetOptions.merge(),
        ).await()
    }
}
