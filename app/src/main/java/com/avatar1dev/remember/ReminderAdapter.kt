package com.avatar1dev.remember

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupMenu
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.materialswitch.MaterialSwitch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// Night Call list. Flat for "Later today", sectioned by day for "All reminders".
class ReminderAdapter(
    context: Context,
    private val showAlert: Boolean,
    private val onEdit: (Reminder) -> Unit,
    private val onDelete: (Reminder) -> Unit,
    private val onToggle: (Reminder, Boolean) -> Unit,
    private val onStar: (Reminder) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val appContext = context.applicationContext
    private val rows = mutableListOf<Any>() // String header or Reminder
    private val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dayFmt = SimpleDateFormat("EEE dd MMM", Locale.getDefault())
    private val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    fun submitFlat(list: List<Reminder>) {
        rows.clear()
        rows.addAll(list)
        notifyDataSetChanged()
    }

    fun submitSectioned(list: List<Reminder>) {
        rows.clear()
        var lastKey = ""
        for (r in list.sortedBy { it.at }) {
            val key = keyFmt.format(Date(r.at))
            if (key != lastKey) {
                rows.add(dayLabel(r.at))
                lastKey = key
            }
            rows.add(r)
        }
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = rows.size

    override fun getItemViewType(position: Int): Int =
        if (rows[position] is String) 0 else 1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == 0) {
            HeaderHolder(inflater.inflate(R.layout.item_schedule_header, parent, false))
        } else {
            ItemHolder(inflater.inflate(R.layout.item_reminder, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is HeaderHolder -> holder.headerText.text = rows[position] as String
            is ItemHolder -> bindItem(holder, rows[position] as Reminder)
        }
    }

    private fun bindItem(holder: ItemHolder, item: Reminder) {
        val context = holder.itemView.context
        holder.timeText.text = timeFmt.format(Date(item.at))
        holder.titleText.text = item.title
        holder.itemView.alpha = if (item.enabled) 1f else 0.55f

        val repeat = repeatLabel(context, item.repeat, item.timesPerDay)
        holder.metaText.text = if (showAlert) {
            val alert = when (item.alertType) {
                Reminder.ALERT_ALARM -> context.getString(R.string.alert_alarm)
                Reminder.ALERT_NOTIFY -> context.getString(R.string.alert_notify)
                else -> context.getString(R.string.alert_call)
            }
            repeat + " · " + alert
        } else {
            repeat
        }

        holder.toggleSwitch.setOnCheckedChangeListener(null)
        holder.toggleSwitch.isChecked = item.enabled
        holder.toggleSwitch.setOnCheckedChangeListener { _, checked -> onToggle(item, checked) }

        holder.itemView.setOnClickListener { onEdit(item) }
        holder.itemView.setOnLongClickListener { v ->
            val popup = PopupMenu(context, v)
            popup.menu.add(0, 1, 0, if (item.starred) context.getString(R.string.menu_unstar) else context.getString(R.string.menu_star))
            popup.menu.add(0, 2, 1, context.getString(R.string.action_delete))
            popup.setOnMenuItemClickListener { mi ->
                when (mi.itemId) {
                    1 -> {
                        onStar(item)
                        true
                    }
                    2 -> {
                        onDelete(item)
                        true
                    }
                    else -> false
                }
            }
            popup.show()
            true
        }
    }

    private fun repeatLabel(context: Context, repeat: Int, timesPerDay: Int): String = when (repeat) {
        Reminder.REPEAT_DAILY -> context.getString(R.string.repeat_daily)
        Reminder.REPEAT_WEEKDAYS -> context.getString(R.string.repeat_weekdays_short)
        Reminder.REPEAT_WEEKLY -> context.getString(R.string.repeat_weekly)
        Reminder.REPEAT_DAILY_TIMES -> {
            val n = timesPerDay.coerceIn(2, 6)
            if (n == 2) context.getString(R.string.repeat_twice_daily) else context.getString(R.string.repeat_times_daily_fmt, n)
        }
        else -> context.getString(R.string.repeat_once)
    }

    private fun dayLabel(at: Long): String {
        val today = Calendar.getInstance()
        val target = Calendar.getInstance().apply { timeInMillis = at }
        val tomorrow = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        return when {
            keyFmt.format(target.time) == keyFmt.format(today.time) -> appContext.getString(R.string.day_today)
            keyFmt.format(target.time) == keyFmt.format(tomorrow.time) -> appContext.getString(R.string.day_tomorrow)
            else -> dayFmt.format(Date(at))
        }
    }

    class HeaderHolder(v: View) : RecyclerView.ViewHolder(v) {
        val headerText: TextView = v.findViewById(R.id.headerText)
    }

    class ItemHolder(v: View) : RecyclerView.ViewHolder(v) {
        val timeText: TextView = v.findViewById(R.id.timeText)
        val titleText: TextView = v.findViewById(R.id.titleText)
        val metaText: TextView = v.findViewById(R.id.metaText)
        val toggleSwitch: MaterialSwitch = v.findViewById(R.id.toggleSwitch)
    }
}
