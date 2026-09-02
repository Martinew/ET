package com.example.adeschedule

import org.json.JSONArray
import org.json.JSONObject

/**
 * Représente un cours (VEVENT) déjà filtré pour le groupe de l'utilisateur.
 */
data class ScheduleEvent(
    val uid: String,
    val sequence: Long,
    val summary: String,
    val location: String,
    val description: String,
    val startMillis: Long,
    val endMillis: Long
) {
    // Empreinte du contenu "visible" -> permet de détecter un changement même si
    // le SEQUENCE n'a pas bougé (arrive parfois côté ADE).
    fun contentSignature(): String =
        "$summary|$location|$startMillis|$endMillis"

    fun toJson(): JSONObject = JSONObject().apply {
        put("uid", uid)
        put("sequence", sequence)
        put("summary", summary)
        put("location", location)
        put("description", description)
        put("start", startMillis)
        put("end", endMillis)
    }

    companion object {
        fun fromJson(o: JSONObject): ScheduleEvent = ScheduleEvent(
            uid = o.getString("uid"),
            sequence = o.optLong("sequence", 0L),
            summary = o.optString("summary", ""),
            location = o.optString("location", ""),
            description = o.optString("description", ""),
            startMillis = o.optLong("start", 0L),
            endMillis = o.optLong("end", 0L)
        )
    }
}

fun List<ScheduleEvent>.toJsonArray(): String {
    val arr = JSONArray()
    forEach { arr.put(it.toJson()) }
    return arr.toString()
}

fun jsonArrayToEvents(json: String?): List<ScheduleEvent> {
    if (json.isNullOrBlank()) return emptyList()
    return try {
        val arr = JSONArray(json)
        (0 until arr.length()).map { ScheduleEvent.fromJson(arr.getJSONObject(it)) }
    } catch (e: Exception) {
        emptyList()
    }
}
