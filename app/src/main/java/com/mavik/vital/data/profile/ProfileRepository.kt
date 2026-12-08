package com.mavik.vital.data.profile

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.mavik.vital.data.mapDistinctOnDefault
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/** users/{uid}/profile/main — goals, body settings, reminder times. */
class ProfileRepository(
    private val firestore: FirebaseFirestore,
) {
    private fun ref(uid: String) =
        firestore.collection("users").document(uid).collection("profile").document("main")

    fun observe(uid: String): Flow<Profile> = callbackFlow {
        val registration = ref(uid).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            trySend(snapshot)
        }
        awaitClose { registration.remove() }
    }.mapDistinctOnDefault { snap ->
        snap?.toProfile() ?: Profile()
    }

    suspend fun get(uid: String): Profile = withContext(Dispatchers.IO) {
        ref(uid).get().await().toProfile()
    }

    suspend fun save(uid: String, profile: Profile) = withContext(Dispatchers.IO) {
        val map = profile.toFirestoreMap().toMutableMap()
        @Suppress("UNCHECKED_CAST")
        val goals = (map["goals"] as Map<String, Any?>).toMutableMap()
        if (goals["targetWeightKg"] == null) goals.remove("targetWeightKg")
        map["goals"] = goals
        if (profile.heightCm == null) map.remove("heightCm")
        ref(uid).set(map, SetOptions.merge()).await()
    }
}
