package com.mavik.vital.data.sleep

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.Instant

private val Context.sleepStore by preferencesDataStore(name = "sleep")

data class OpenSessionRef(val id: String, val start: Instant)

/**
 * Local copy of the open sleep session (survives app kill and reboot, readable by
 * receivers without the UI) and the session waiting for a quality rating.
 */
class SleepPrefs(context: Context) {
    private val store = context.applicationContext.sleepStore

    val openSession: Flow<OpenSessionRef?> = store.data.map { prefs ->
        val id = prefs[OPEN_ID] ?: return@map null
        val start = prefs[OPEN_START] ?: return@map null
        OpenSessionRef(id, Instant.ofEpochMilli(start))
    }

    val pendingQualityId: Flow<String?> = store.data.map { it[PENDING_QUALITY_ID] }

    suspend fun currentOpenSession(): OpenSessionRef? = openSession.first()

    suspend fun setOpenSession(ref: OpenSessionRef?) {
        store.edit { prefs ->
            if (ref == null) {
                prefs.remove(OPEN_ID)
                prefs.remove(OPEN_START)
            } else {
                prefs[OPEN_ID] = ref.id
                prefs[OPEN_START] = ref.start.toEpochMilli()
            }
        }
    }

    suspend fun clearAll() {
        store.edit { it.clear() }
    }

    suspend fun setPendingQuality(id: String?) {
        store.edit { prefs ->
            if (id == null) prefs.remove(PENDING_QUALITY_ID) else prefs[PENDING_QUALITY_ID] = id
        }
    }

    private companion object {
        val OPEN_ID = stringPreferencesKey("open_session_id")
        val OPEN_START = longPreferencesKey("open_session_start")
        val PENDING_QUALITY_ID = stringPreferencesKey("pending_quality_session_id")
    }
}
