package com.mavik.vital.data.account

import android.app.NotificationManager
import android.content.Context
import android.util.Log
import androidx.work.WorkManager
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.mavik.vital.data.ai.AiPrefs
import com.mavik.vital.data.auth.AuthRepository
import com.mavik.vital.data.photos.PhotoStore
import com.mavik.vital.data.sleep.SleepPrefs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/**
 * Deletes everything about the signed-in user: all Firestore data under users/{uid},
 * the data stored on this phone (photos, AI settings, sleep state, reminders), and the account itself.
 * Order: re-confirm identity → cloud data → local data → account.
 */
class AccountDeleter(
    private val appContext: Context,
    private val firestore: FirebaseFirestore,
    private val authRepository: AuthRepository,
    private val photoStore: PhotoStore,
    private val aiPrefs: AiPrefs,
    private val sleepPrefs: SleepPrefs,
) {
    sealed interface Result {
        data object Done : Result
        data object Cancelled : Result
        data class Failed(val message: String) : Result
    }

    suspend fun deleteEverything(uid: String): Result {
        // 1. Recent sign-in is required by Firebase before an account can be deleted.
        authRepository.reauthenticate().onFailure { e ->
            return if (e is androidx.credentials.exceptions.GetCredentialCancellationException) {
                Result.Cancelled
            } else {
                Log.w(TAG, "Re-authentication failed", e)
                Result.Failed("Couldn't confirm your Google account. Nothing was deleted.")
            }
        }

        // 2. Cloud data (must reach the server, so being offline fails safely).
        try {
            withTimeout(CLOUD_TIMEOUT_MS) { wipeCloud(uid) }
        } catch (e: CancellationException) {
            if (e is kotlinx.coroutines.TimeoutCancellationException) {
                return Result.Failed("Couldn't reach the server. Check your connection and try again.")
            }
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Cloud deletion failed", e)
            return Result.Failed("Couldn't delete your data from the server. Check your connection and try again.")
        }

        // 3. Data on this phone.
        withContext(Dispatchers.IO) {
            runCatching { photoStore.deleteAll() }
            runCatching { aiPrefs.clearAll() }
            runCatching { sleepPrefs.clearAll() }
            runCatching { appContext.getSharedPreferences("step_sensor", Context.MODE_PRIVATE).edit().clear().apply() }
            runCatching { WorkManager.getInstance(appContext).cancelAllWork() }
            runCatching {
                (appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancelAll()
            }
        }

        // 4. The account itself.
        authRepository.deleteAccount().onFailure { e ->
            Log.e(TAG, "Account deletion failed after data wipe", e)
            authRepository.signOut()
            return Result.Failed(
                "Your data was deleted, but the sign-in account could not be removed. " +
                    "You have been signed out; remove access at myaccount.google.com if you wish.",
            )
        }
        return Result.Done
    }

    private suspend fun wipeCloud(uid: String) {
        val userDoc = firestore.collection("users").document(uid)
        for (name in COLLECTIONS) {
            val col = userDoc.collection(name)
            while (true) {
                // Source.SERVER: never silently "delete" only a local cache.
                val docs = col.limit(BATCH).get(Source.SERVER).await().documents
                if (docs.isEmpty()) break
                val batch = firestore.batch()
                docs.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
        }
        userDoc.delete().await()
    }

    companion object {
        private const val TAG = "Vital"
        private const val BATCH = 400L
        private const val CLOUD_TIMEOUT_MS = 120_000L
        private val COLLECTIONS = listOf(
            "days", "sleep", "workouts", "habits", "medicines", "measurements", "analyses", "profile",
        )
    }
}
