package com.mavik.vital.data.checklist

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot

/** Habit or medicine/supplement definition (users/{uid}/habits|medicines/{id}). */
data class TrackedItem(
    val id: String,
    val name: String,
    val order: Int,
    val archived: Boolean,
    val createdAt: Timestamp?,
)

fun DocumentSnapshot.toTrackedItem(): TrackedItem? {
    if (!exists()) return null
    return TrackedItem(
        id = id,
        name = getString("name") ?: return null,
        order = (get("order") as? Number)?.toInt() ?: 0,
        archived = getBoolean("archived") ?: false,
        createdAt = getTimestamp("createdAt"),
    )
}
