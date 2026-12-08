package com.mavik.vital.data.measurements

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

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
            trySend(
                snapshot?.documents
                    ?.mapNotNull { it.toMeasurement() }
                    ?.sortedBy { it.date }
                    .orEmpty(),
            )
        }
        awaitClose { registration.remove() }
    }

    suspend fun get(uid: String, dateKey: String): Measurement? {
        val snap = col(uid).document(dateKey).get().await()
        return snap.takeIf { it.exists() }?.toMeasurement()
    }

    suspend fun fetchAll(uid: String): List<Measurement> =
        col(uid).get().await()
            .documents.mapNotNull { it.toMeasurement() }
            .sortedBy { it.date }

    /**
     * Saves (or merges) a check-in for [dateKey]. Site values are one-decimal cm.
     * Missing sites are omitted so skips stay missing.
     */
    suspend fun save(
        uid: String,
        dateKey: String,
        sites: Map<String, Double>,
        morningWeightKg: Double?,
        note: String = "",
    ) {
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
