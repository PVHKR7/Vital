package com.mavik.vital.data.sleep

import android.util.Log
import com.mavik.vital.domain.sleep.SleepSpan
import com.mavik.vital.domain.sleep.durationMinutes
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.time.Instant

/**
 * Single place that turns the sleep toggle on/off. Used by the Today screen and by
 * the notification's "I'm awake" receiver, so both paths behave the same.
 *
 * Firestore writes are started first (they land in the local cache synchronously),
 * then DataStore and the notification are updated, then the server ack is awaited.
 */
class SleepController(
    private val repository: SleepRepository,
    private val prefs: SleepPrefs,
    private val notifier: SleepNotifier,
) {
    /** Starts a session unless one is already open (only one may be open). */
    suspend fun goToSleep(uid: String, now: Instant = Instant.now()) = coroutineScope {
        if (prefs.currentOpenSession() != null) return@coroutineScope
        val id = repository.newSessionId(uid)
        val write = async(start = CoroutineStart.UNDISPATCHED) { repository.start(uid, id, now) }
        prefs.setOpenSession(OpenSessionRef(id, now))
        notifier.showSleeping(now)
        write.await()
        Log.i(TAG, "Sleep started")
    }

    /** Ends the open session; it then waits for a quality rating. Returns the ended session id. */
    suspend fun wakeUp(uid: String, fromNotification: Boolean, now: Instant = Instant.now()): String? = coroutineScope {
        val open = prefs.currentOpenSession() ?: return@coroutineScope null
        val write = async(start = CoroutineStart.UNDISPATCHED) { repository.end(uid, open.id, now) }
        prefs.setOpenSession(null)
        prefs.setPendingQuality(open.id)
        notifier.cancelSleeping()
        if (fromNotification) notifier.showQualityPrompt(SleepSpan(open.start, now).durationMinutes())
        write.await()
        Log.i(TAG, "Sleep ended")
        open.id
    }

    suspend fun rateQuality(uid: String, sessionId: String, quality: Int) {
        prefs.setPendingQuality(null)
        notifier.cancelQualityPrompt()
        repository.setQuality(uid, sessionId, quality)
    }

    suspend fun skipQuality() {
        prefs.setPendingQuality(null)
        notifier.cancelQualityPrompt()
    }

    /**
     * Keeps DataStore + notification in line with Firestore (e.g. after reinstall, or a
     * session ended from the notification while the app was closed). An empty result is
     * only trusted when it comes from the server, not the local cache.
     */
    suspend fun syncWith(state: OpenSessionState) {
        val local = prefs.currentOpenSession()
        val remote = state.session
        when {
            remote != null && local?.id != remote.id -> {
                prefs.setOpenSession(OpenSessionRef(remote.id, remote.start))
                notifier.showSleeping(remote.start)
            }
            remote != null -> notifier.showSleeping(remote.start)
            local != null && !state.fromCache -> {
                prefs.setOpenSession(null)
                notifier.cancelSleeping()
            }
        }
    }

    /** Re-posts the ongoing notification after a reboot or app update. */
    suspend fun restoreNotification() {
        prefs.currentOpenSession()?.let { notifier.showSleeping(it.start) }
    }

    private companion object {
        const val TAG = "Vital"
    }
}
