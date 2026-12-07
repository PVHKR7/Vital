package com.mavik.vital.data.days

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.time.LocalDate

class DayRepository(
    private val firestore: FirebaseFirestore,
) {
    /** Writes a minimal test day document at users/{uid}/days/{today}. */
    suspend fun writeTestDay(uid: String): Result<Unit> = runCatching {
        val today = LocalDate.now().toString()
        val data = mapOf(
            "date" to today,
            "updatedAt" to FieldValue.serverTimestamp(),
        )
        firestore.collection("users")
            .document(uid)
            .collection("days")
            .document(today)
            .set(data, SetOptions.merge())
            .await()
    }
}
