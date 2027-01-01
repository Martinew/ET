package com.example.adeschedule

/**
 * Configuration de l'appli. Modifie ces valeurs si besoin (ex: si tu changes de groupe
 * ou si ADE change ton URL de flux iCal).
 */
object Config {

    // URL de ton flux iCal permanent (celle avec "data=..." récupérée via
    // Export > iCalendar dans ADE). Elle reste valable toute l'année.
    const val ICS_URL: String =
url a mettree
    // Le jeton qui identifie ton (sous-)groupe dans les événements ADE.
    // Les cours "classe entière" et "groupe 2 entier (2A+2B)" contiennent tous ce jeton,
    // donc les garder revient à filtrer sur ce seul mot.
    const val GROUP_TOKEN: String = "Gr2A"

    // Intervalle de vérification en arrière-plan (minimum accepté par Android : 15 min).
    const val SYNC_INTERVAL_HOURS: Long = 1L

    const val PREFS_NAME = "ade_schedule_prefs"
    const val KEY_LAST_STATE = "last_state_json"
    const val KEY_LAST_EVENTS = "last_events_json"
    const val KEY_LAST_SYNC = "last_sync_millis"

    const val NOTIFICATION_CHANNEL_ID = "schedule_changes"
}
