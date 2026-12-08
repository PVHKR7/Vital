package com.mavik.vital.data.analyses

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.mavik.vital.domain.ai.AnalysisResultJson
import com.mavik.vital.domain.ai.AnalysisSiteNote
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class AnalysisRepository(
    private val firestore: FirebaseFirestore,
) {
    private fun col(uid: String) =
        firestore.collection("users").document(uid).collection("analyses")

    fun observeAll(uid: String): Flow<List<BodyAnalysis>> = callbackFlow {
        val registration = col(uid).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(
                snapshot?.documents
                    ?.mapNotNull { it.toBodyAnalysis() }
                    ?.sortedByDescending { it.checkInDate }
                    .orEmpty(),
            )
        }
        awaitClose { registration.remove() }
    }

    fun observe(uid: String, checkInDate: String): Flow<BodyAnalysis?> = callbackFlow {
        val registration = col(uid).document(checkInDate).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot?.toBodyAnalysis())
        }
        awaitClose { registration.remove() }
    }

    suspend fun get(uid: String, checkInDate: String): BodyAnalysis? {
        val snap = col(uid).document(checkInDate).get().await()
        return snap.takeIf { it.exists() }?.toBodyAnalysis()
    }

    suspend fun save(
        uid: String,
        checkInDate: String,
        comparedTo: String,
        provider: String,
        model: String,
        photosSent: Boolean,
        result: AnalysisResultJson,
    ) {
        // Never store base URL or API key.
        val data = mapOf(
            "checkInDate" to checkInDate,
            "comparedTo" to comparedTo,
            "provider" to provider,
            "model" to model,
            "photosSent" to photosSent,
            "createdAt" to FieldValue.serverTimestamp(),
            "result" to result.toFirestoreMap(),
        )
        col(uid).document(checkInDate).set(data).await()
    }
}

private fun AnalysisResultJson.toFirestoreMap(): Map<String, Any> = mapOf(
    "headline" to headline,
    "losing" to losing.map { it.toMap() },
    "gaining" to gaining.map { it.toMap() },
    "stable" to stable.map { it.toMap() },
    "balance" to balance.map { it.toMap() },
    "weightContext" to weightContext,
    "photoNotes" to photoNotes,
    "whatsWorking" to whatsWorking,
    "focusNext" to focusNext,
    "encouragement" to encouragement,
)

private fun AnalysisSiteNote.toMap(): Map<String, Any> = mapOf(
    "site" to site,
    "changeCm" to changeCm,
    "comment" to comment,
)
