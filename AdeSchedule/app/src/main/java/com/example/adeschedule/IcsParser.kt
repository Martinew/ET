package com.example.adeschedule

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Petit parseur ICS "fait maison" (pas besoin de librairie externe).
 * Gère : le "unfolding" des lignes RFC5545 (les lignes qui commencent par un espace
 * sont la suite de la ligne précédente), les blocs VEVENT, et les champs qui nous
 * intéressent (DTSTART, DTEND, SUMMARY, LOCATION, DESCRIPTION, UID, SEQUENCE).
 */
object IcsParser {

    private val UTC_FORMAT = SimpleDateFormat("yyyyMMdd'T'HHmmss'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    private val FLOATING_FORMAT = SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.US)

    fun parse(icsText: String): List<ScheduleEvent> {
        val unfolded = unfold(icsText)
        val events = mutableListOf<ScheduleEvent>()

        var inEvent = false
        var uid = ""
        var sequence = 0L
        var summary = ""
        var location = ""
        var description = ""
        var start = 0L
        var end = 0L

        for (rawLine in unfolded) {
            val line = rawLine
            when {
                line == "BEGIN:VEVENT" -> {
                    inEvent = true
                    uid = ""; sequence = 0L; summary = ""; location = ""; description = ""
                    start = 0L; end = 0L
                }
                line == "END:VEVENT" -> {
                    if (inEvent && uid.isNotBlank() && start > 0L) {
                        events.add(
                            ScheduleEvent(
                                uid = uid,
                                sequence = sequence,
                                summary = summary,
                                location = location,
                                description = description,
                                startMillis = start,
                                endMillis = end
                            )
                        )
                    }
                    inEvent = false
                }
                inEvent -> {
                    val idx = line.indexOf(':')
                    if (idx <= 0) continue
                    val rawKey = line.substring(0, idx)
                    val value = line.substring(idx + 1)
                    // La clé peut avoir des paramètres, ex: "DTSTART;TZID=Europe/Paris"
                    val key = rawKey.substringBefore(';')

                    when (key) {
                        "UID" -> uid = value
                        "SEQUENCE" -> sequence = value.toLongOrNull() ?: 0L
                        "SUMMARY" -> summary = unescape(value)
                        "LOCATION" -> location = unescape(value)
                        "DESCRIPTION" -> description = unescape(value)
                        "DTSTART" -> start = parseDate(value)
                        "DTEND" -> end = parseDate(value)
                    }
                }
            }
        }
        return events
    }

    /** Filtre : garde uniquement les événements où le token de groupe apparaît. */
    fun filterForGroup(events: List<ScheduleEvent>, groupToken: String): List<ScheduleEvent> {
        return events.filter {
            it.description.contains(groupToken, ignoreCase = true) ||
                it.summary.contains(groupToken, ignoreCase = true)
        }.sortedBy { it.startMillis }
    }

    private fun parseDate(value: String): Long {
        return try {
            if (value.endsWith("Z")) {
                UTC_FORMAT.parse(value)?.time ?: 0L
            } else {
                FLOATING_FORMAT.parse(value)?.time ?: 0L
            }
        } catch (e: Exception) {
            0L
        }
    }

    private fun unescape(value: String): String {
        return value
            .replace("\\n", "\n")
            .replace("\\N", "\n")
            .replace("\\,", ",")
            .replace("\\;", ";")
            .replace("\\\\", "\\")
            .trim()
    }

    /** RFC5545 line unfolding: une ligne qui commence par un espace ou une tab
     * est la continuation de la ligne précédente. */
    private fun unfold(text: String): List<String> {
        val rawLines = text.split("\r\n", "\n")
        val result = mutableListOf<String>()
        for (line in rawLines) {
            if ((line.startsWith(" ") || line.startsWith("\t")) && result.isNotEmpty()) {
                result[result.size - 1] = result[result.size - 1] + line.substring(1)
            } else {
                result.add(line)
            }
        }
        return result
    }
}
