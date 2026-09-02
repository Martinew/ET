package com.example.adeschedule

/**
 * Configuration de l'appli. Modifie ces valeurs si besoin (ex: si tu changes de groupe
 * ou si ADE change ton URL de flux iCal).
 */
object Config {

    // URL de ton flux iCal permanent (celle avec "data=..." récupérée via
    // Export > iCalendar dans ADE). Elle reste valable toute l'année.
    const val ICS_URL: String =
        "https://edtweb.univ-cotedazur.fr/jsp/custom/modules/plannings/anonymous_cal.jsp?data=2f0df388abd0c5f4ec5a0619c51cbfbd48b1c91469c8f6994cc74fe544b1ee0e4b07101a2dcb419110bab57631c0281891ea214f15334df91f2aa0b5942af0aeeb620a046cd4e658fa27812d643cabc1f2cc9d4cedd5cbf73d4bb468b6f18eba,1"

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
