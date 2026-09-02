package com.example.adeschedule

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class DiffResult(
    val added: List<ScheduleEvent>,
    val removed: List<ScheduleEvent>,
    val changed: List<ScheduleEvent>
) {
    val hasChanges: Boolean get() = added.isNotEmpty() || removed.isNotEmpty() || changed.isNotEmpty()
}

class ScheduleRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences(Config.PREFS_NAME, Context.MODE_PRIVATE)

    /** Télécharge le flux ICS brut depuis l'URL configurée. */
    fun downloadIcs(): String {
        val url = URL(Config.ICS_URL)
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 15000
        conn.readTimeout = 15000
        conn.requestMethod = "GET"
        conn.setRequestProperty("User-Agent", "AdeSchedule-Android/1.0")
        return try {
            conn.inputStream.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
            }
        } finally {
            conn.disconnect()
        }
    }

    /** Récupère, parse, filtre pour le groupe configuré. */
    fun fetchFilteredEvents(): List<ScheduleEvent> {
        val raw = downloadIcs()
        val all = IcsParser.parse(raw)
        return IcsParser.filterForGroup(all, Config.GROUP_TOKEN)
    }

    fun loadCachedEvents(): List<ScheduleEvent> =
        jsonArrayToEvents(prefs.getString(Config.KEY_LAST_EVENTS, null))

    fun saveEvents(events: List<ScheduleEvent>) {
        prefs.edit()
            .putString(Config.KEY_LAST_EVENTS, events.toJsonArray())
            .putLong(Config.KEY_LAST_SYNC, System.currentTimeMillis())
            .apply()
    }

    fun lastSyncMillis(): Long = prefs.getLong(Config.KEY_LAST_SYNC, 0L)

    /** Compare la nouvelle liste à celle stockée précédemment. */
    fun diff(previous: List<ScheduleEvent>, current: List<ScheduleEvent>): DiffResult {
        val prevByUid = previous.associateBy { it.uid }
        val currByUid = current.associateBy { it.uid }

        val added = current.filter { it.uid !in prevByUid }
        val removed = previous.filter { it.uid !in currByUid }
        val changed = current.filter { new ->
            val old = prevByUid[new.uid] ?: return@filter false
            old.sequence != new.sequence || old.contentSignature() != new.contentSignature()
        }

        return DiffResult(added, removed, changed)
    }
}
