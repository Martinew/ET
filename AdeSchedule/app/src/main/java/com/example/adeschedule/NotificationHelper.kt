package com.example.adeschedule

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.text.SimpleDateFormat
import java.util.Locale

object NotificationHelper {

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                Config.NOTIFICATION_CHANNEL_ID,
                context.getString(R.string.channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_description)
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun baseBuilder(context: Context, title: String, text: String): NotificationCompat.Builder {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, Config.NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_my_calendar)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
    }

    fun notifyDiff(context: Context, diff: DiffResult) {
        ensureChannel(context)
        val manager = NotificationManagerCompat.from(context)
        val fmt = SimpleDateFormat("EEE dd/MM HH:mm", Locale.FRENCH)
        var notifId = (System.currentTimeMillis() % 100000).toInt()

        diff.added.forEach { e ->
            val text = "${fmt.format(e.startMillis)} — ${e.location.ifBlank { "salle non précisée" }}"
            postSafe(manager, notifId++, baseBuilder(context, "Nouveau cours : ${e.summary}", text))
        }
        diff.removed.forEach { e ->
            val text = "${fmt.format(e.startMillis)} — ${e.location.ifBlank { "" }}"
            postSafe(manager, notifId++, baseBuilder(context, "Cours supprimé : ${e.summary}", text))
        }
        diff.changed.forEach { e ->
            val text = "Nouvel horaire/salle : ${fmt.format(e.startMillis)} — ${e.location.ifBlank { "salle non précisée" }}"
            postSafe(manager, notifId++, baseBuilder(context, "Cours modifié : ${e.summary}", text))
        }
    }

    private fun postSafe(manager: NotificationManagerCompat, id: Int, builder: NotificationCompat.Builder) {
        try {
            manager.notify(id, builder.build())
        } catch (se: SecurityException) {
            // Permission POST_NOTIFICATIONS pas encore accordée (Android 13+) : on ignore silencieusement.
        }
    }
}
