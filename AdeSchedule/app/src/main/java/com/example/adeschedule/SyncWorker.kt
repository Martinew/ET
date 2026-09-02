package com.example.adeschedule

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.Constraints
import androidx.work.NetworkType
import androidx.work.Result
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.TimeUnit

/**
 * Tâche exécutée périodiquement en arrière-plan (toutes les Config.SYNC_INTERVAL_HOURS) :
 * télécharge le flux ADE, filtre pour le groupe, compare à la version précédente,
 * notifie les changements, puis sauvegarde le nouvel état.
 *
 * Note : Android impose un minimum de 15 minutes entre deux exécutions périodiques,
 * et peut retarder l'exécution en mode veille profonde (Doze) pour économiser la batterie.
 * Ce n'est donc pas du "temps réel" strict, mais ça reste très réactif en usage normal.
 */
class SyncWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val repo = ScheduleRepository(applicationContext)
            val previous = repo.loadCachedEvents()
            val current = repo.fetchFilteredEvents()

            val diff = repo.diff(previous, current)
            repo.saveEvents(current)

            if (diff.hasChanges && previous.isNotEmpty()) {
                // On ne notifie pas au tout premier lancement (previous vide),
                // sinon on recevrait une notif pour chaque cours existant.
                NotificationHelper.notifyDiff(applicationContext, diff)
            }

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "ade_schedule_sync"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<SyncWorker>(
                Config.SYNC_INTERVAL_HOURS, TimeUnit.HOURS
            ).setConstraints(constraints).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun runOnceNow(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = androidx.work.OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueue(request)
        }
    }
}
