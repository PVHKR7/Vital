package com.mavik.vital.data.measurements

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.mavik.vital.data.mapDistinctOnDefault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class MeasurementRepository(
    private val firestore: FirebaseFirestore,
) {
    private fun col(uid: String) =
        firestore.collection("users").document(uid).collection("measurements")

    fun observeAll(uid: String): Flow<List<Measurement>> = callbackFlow {
        val registration = col(uid).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot?.documents.orEmpty())
        }
        awaitClose { registration.remove() }
    }.mapDistinctOnDefault { docs ->
        docs.mapNotNull { it.toMeasurement() }.sortedBy { it.date }
    }

    suspend fun get(uid: String, dateKey: String): Measurement? = withContext(Dispatchers.IO) {
        val snap = col(uid).document(dateKey).get().await()
        snap.takeIf { it.exists() }?.toMeasurement()
    }

    suspend fun fetchAll(uid: String): List<Measurement> = withContext(Dispatchers.IO) {
        col(uid).get().await()
            .documents.mapNotNull { it.toMeasurement() }
            .sortedBy { it.date }
    }

    suspend fun save(
        uid: String,
        dateKey: String,
        sites: Map<String, Double>,
        morningWeightKg: Double?,
        note: String = "",
    ) = withContext(Dispatchers.IO) {
        val rounded = sites.mapValues { (_, v) -> (Math.round(v * 10.0) / 10.0) }
        val data = buildMap<String, Any> {
            put("date", dateKey)
            put("sites", rounded)
            put("note", note.trim())
            put("at", FieldValue.serverTimestamp())
            if (morningWeightKg != null) put("morningWeightKg", morningWeightKg)
        }
        col(uid).document(dateKey).set(data, SetOptions.merge()).await()
    }
}
