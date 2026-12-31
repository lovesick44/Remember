package com.avatar1dev.remember

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object ReminderStore {
    // Keep the same SharedPreferences file and keys so existing reminders survive upgrades.
    private const val PREFS = "remember_prefs"
    private const val KEY = "reminders"
    private const val KEY_LAST_ID = "last_id"

    fun load(context: Context): MutableList<Reminder> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "[]")
        val list = mutableListOf<Reminder>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    Reminder(
                        o.getLong("id"),
                        o.getString("title"),
                        o.getLong("at"),
                        o.optInt("repeat", Reminder.REPEAT_NONE),
                        o.optBoolean("enabled", true),
                        o.optBoolean("starred", false),
                        o.optString("category", "General").ifEmpty { "General" },
                        o.optString("alertType", Reminder.ALERT_CALL).ifEmpty { Reminder.ALERT_CALL },
                        o.optLong("snoozeAt", 0L),
                        o.optString("note", ""),
                        o.optInt("timesPerDay", 0)
                    )
                )
            }
        } catch (_: Exception) {
        }
        return list
    }

    fun save(context: Context, list: List<Reminder>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(
                JSONObject()
                    .put("id", r.id)
                    .put("title", r.title)
                    .put("at", r.at)
                    .put("repeat", r.repeat)
                    .put("enabled", r.enabled)
                    .put("starred", r.starred)
                    .put("category", r.category)
                    .put("alertType", r.alertType)
                    .put("snoozeAt", r.snoozeAt)
                    .put("note", r.note)
                    .put("timesPerDay", r.timesPerDay)
            )
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, arr.toString()).apply()
    }

    private fun newId(context: Context): Long {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val last = prefs.getLong(KEY_LAST_ID, 0L)
        val id = maxOf(System.currentTimeMillis(), last + 1)
        prefs.edit().putLong(KEY_LAST_ID, id).apply()
        return id
    }

    fun find(context: Context, id: Long): Reminder? = load(context).firstOrNull { it.id == id }

    fun add(
        context: Context,
        title: String,
        at: Long,
        repeat: Int = Reminder.REPEAT_NONE,
        alertType: String = Reminder.ALERT_CALL,
        note: String = "",
        timesPerDay: Int = 0
    ): Reminder {
        val list = load(context)
        val r = Reminder(
            newId(context), title, at, repeat,
            alertType = alertType, note = note, timesPerDay = timesPerDay
        )
        list.add(r)
        save(context, list)
        return r
    }

    fun update(context: Context, r: Reminder) {
        val list = load(context)
        val i = list.indexOfFirst { it.id == r.id }
        if (i >= 0) {
            list[i] = r
            save(context, list)
        }
    }

    // Insert the reminder, or replace the one with the same id.
    fun put(context: Context, r: Reminder) {
        val list = load(context)
        val i = list.indexOfFirst { it.id == r.id }
        if (i >= 0) list[i] = r else list.add(r)
        save(context, list)
    }

    fun remove(context: Context, id: Long) {
        val list = load(context).filter { it.id != id }.toMutableList()
        save(context, list)
    }
}
