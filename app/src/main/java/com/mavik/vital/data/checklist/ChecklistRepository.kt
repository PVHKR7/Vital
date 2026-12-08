package com.mavik.vital.data.checklist

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Habit or medicine definitions. Items are archived, never hard-deleted,
 * so historical day checkmarks stay meaningful.
 */
class ChecklistRepository(
    private val firestore: FirebaseFirestore,
    private val collection: String,
) {
    private fun col(uid: String) =
        firestore.collection("users").document(uid).collection(collection)

    fun observeActive(uid: String): Flow<List<TrackedItem>> = callbackFlow {
        val registration = col(uid).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            val items = snapshot?.documents
                ?.mapNotNull { it.toTrackedItem() }
                ?.filterNot { it.archived }
                ?.sortedWith(compareBy({ it.order }, { it.name }))
                .orEmpty()
            trySend(items)
        }
        awaitClose { registration.remove() }
    }

    suspend fun fetchAll(uid: String): List<TrackedItem> =
        col(uid).get().await()
            .documents.mapNotNull { it.toTrackedItem() }
            .sortedWith(compareBy({ it.order }, { it.name }))

    suspend fun add(uid: String, name: String, order: Int) {
        col(uid).document().set(
            mapOf(
                "name" to name.trim(),
                "order" to order,
                "archived" to false,
                "createdAt" to FieldValue.serverTimestamp(),
            ),
        ).await()
    }

    suspend fun rename(uid: String, id: String, name: String) {
        col(uid).document(id).set(mapOf("name" to name.trim()), SetOptions.merge()).await()
    }

    suspend fun archive(uid: String, id: String) {
        col(uid).document(id).set(mapOf("archived" to true), SetOptions.merge()).await()
    }

    companion object {
        const val HABITS = "habits"
        const val MEDICINES = "medicines"
    }
}
