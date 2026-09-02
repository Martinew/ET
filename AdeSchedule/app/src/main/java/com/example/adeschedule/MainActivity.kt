package com.example.adeschedule

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private lateinit var repo: ScheduleRepository
    private lateinit var adapter: ScheduleAdapter
    private lateinit var swipeRefresh: SwipeRefreshLayout
    private lateinit var lastSyncText: TextView
    private lateinit var emptyText: TextView

    private val notifPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* no-op */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repo = ScheduleRepository(applicationContext)

        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        adapter = ScheduleAdapter()
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        swipeRefresh = findViewById(R.id.swipeRefresh)
        lastSyncText = findViewById(R.id.lastSyncText)
        emptyText = findViewById(R.id.emptyText)

        swipeRefresh.setOnRefreshListener { refresh(showToastOnDone = true) }

        requestNotificationPermissionIfNeeded()
        NotificationHelper.ensureChannel(this)
        SyncWorker.schedule(this) // programme la vérification périodique en arrière-plan

        // Affiche immédiatement le cache, puis rafraîchit en réseau.
        renderEvents(repo.loadCachedEvents())
        updateLastSyncLabel()
        refresh(showToastOnDone = false)
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                this, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    private fun refresh(showToastOnDone: Boolean) {
        swipeRefresh.isRefreshing = true
        CoroutineScope(Dispatchers.Main).launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val previous = repo.loadCachedEvents()
                    val current = repo.fetchFilteredEvents()
                    val diff = repo.diff(previous, current)
                    repo.saveEvents(current)
                    if (diff.hasChanges && previous.isNotEmpty()) {
                        NotificationHelper.notifyDiff(applicationContext, diff)
                    }
                    current
                }
            }
            swipeRefresh.isRefreshing = false
            result.onSuccess { events ->
                renderEvents(events)
                updateLastSyncLabel()
                if (showToastOnDone) {
                    Toast.makeText(this@MainActivity, "Emploi du temps à jour", Toast.LENGTH_SHORT).show()
                }
            }.onFailure {
                if (showToastOnDone) {
                    Toast.makeText(
                        this@MainActivity,
                        "Impossible de contacter ADE, réessaie plus tard",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    private fun renderEvents(events: List<ScheduleEvent>) {
        adapter.submit(events)
        emptyText.visibility = if (events.isEmpty()) android.view.View.VISIBLE else android.view.View.GONE
    }

    private fun updateLastSyncLabel() {
        val millis = repo.lastSyncMillis()
        if (millis == 0L) {
            lastSyncText.text = getString(R.string.last_sync_prefix) + "jamais"
        } else {
            val fmt = SimpleDateFormat("dd/MM HH:mm", Locale.FRENCH)
            lastSyncText.text = getString(R.string.last_sync_prefix) + fmt.format(millis)
        }
    }
}
