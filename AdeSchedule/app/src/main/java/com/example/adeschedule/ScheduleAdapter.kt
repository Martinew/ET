package com.example.adeschedule

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

sealed class ListItem {
    data class DayHeader(val label: String) : ListItem()
    data class EventItem(val event: ScheduleEvent) : ListItem()
}

class ScheduleAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private var items: List<ListItem> = emptyList()
    private val timeFmt = SimpleDateFormat("HH:mm", Locale.FRENCH)

    fun submit(events: List<ScheduleEvent>) {
        items = buildListWithHeaders(events)
        notifyDataSetChanged()
    }

    private fun buildListWithHeaders(events: List<ScheduleEvent>): List<ListItem> {
        val dayFmt = SimpleDateFormat("EEEE dd MMMM", Locale.FRENCH)
        val result = mutableListOf<ListItem>()
        var lastDayKey = ""
        val cal = Calendar.getInstance()

        for (e in events) {
            cal.timeInMillis = e.startMillis
            val dayKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
            if (dayKey != lastDayKey) {
                val label = dayFmt.format(e.startMillis).replaceFirstChar { it.uppercase() }
                result.add(ListItem.DayHeader(label))
                lastDayKey = dayKey
            }
            result.add(ListItem.EventItem(e))
        }
        return result
    }

    override fun getItemViewType(position: Int): Int = when (items[position]) {
        is ListItem.DayHeader -> 0
        is ListItem.EventItem -> 1
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == 0) {
            val v = inflater.inflate(R.layout.item_day_header, parent, false)
            HeaderVH(v)
        } else {
            val v = inflater.inflate(R.layout.item_event, parent, false)
            EventVH(v)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is ListItem.DayHeader -> (holder as HeaderVH).bind(item.label)
            is ListItem.EventItem -> (holder as EventVH).bind(item.event, timeFmt)
        }
    }

    override fun getItemCount(): Int = items.size

    class HeaderVH(view: View) : RecyclerView.ViewHolder(view) {
        private val text = view as TextView
        fun bind(label: String) {
            text.text = label
        }
    }

    class EventVH(view: View) : RecyclerView.ViewHolder(view) {
        private val timeText: TextView = view.findViewById(R.id.timeText)
        private val summaryText: TextView = view.findViewById(R.id.summaryText)
        private val locationText: TextView = view.findViewById(R.id.locationText)

        fun bind(e: ScheduleEvent, fmt: SimpleDateFormat) {
            timeText.text = "${fmt.format(e.startMillis)}\n${fmt.format(e.endMillis)}"
            summaryText.text = e.summary
            locationText.text = e.location.ifBlank { "Salle non précisée" }
        }
    }
}
