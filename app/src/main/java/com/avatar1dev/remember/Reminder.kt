package com.avatar1dev.remember

import java.util.Calendar

data class Reminder(
    val id: Long,
    val title: String,
    val at: Long,
    val repeat: Int = REPEAT_NONE,
    val enabled: Boolean = true,
    val starred: Boolean = false,
    val category: String = "General",
    val alertType: String = ALERT_CALL,
    // When > 0 the reminder rings again at this time (Snooze 10 min), then returns to its normal schedule.
    val snoozeAt: Long = 0L,
    // Optional note shown in the reminder sheet and on the day's stone in the Road.
    val note: String = ""
) {
    companion object {
        const val REPEAT_NONE = 0
        const val REPEAT_DAILY = 1
        const val REPEAT_WEEKDAYS = 2
        const val REPEAT_WEEKLY = 3
        const val ALERT_CALL = "call"
        const val ALERT_ALARM = "alarm"
        const val ALERT_NOTIFY = "notify"
    }
}

object Repeats {
    val all = listOf(
        Reminder.REPEAT_NONE,
        Reminder.REPEAT_DAILY,
        Reminder.REPEAT_WEEKDAYS,
        Reminder.REPEAT_WEEKLY
    )

    fun label(repeat: Int): String = when (repeat) {
        Reminder.REPEAT_DAILY -> "Every day"
        Reminder.REPEAT_WEEKDAYS -> "Weekdays (Mon-Fri)"
        Reminder.REPEAT_WEEKLY -> "Every week"
        else -> "Once"
    }

    fun shortLabel(repeat: Int): String = when (repeat) {
        Reminder.REPEAT_DAILY -> "Daily"
        Reminder.REPEAT_WEEKDAYS -> "Weekdays"
        Reminder.REPEAT_WEEKLY -> "Weekly"
        else -> ""
    }

    // Return the next time for this repeat rule after now.
    fun nextAt(at: Long, repeat: Int, now: Long = System.currentTimeMillis()): Long {
        if (repeat == Reminder.REPEAT_NONE) return at
        val c = Calendar.getInstance()
        c.timeInMillis = at
        val stepDays = if (repeat == Reminder.REPEAT_WEEKLY) 7 else 1
        var guard = 0
        while (c.timeInMillis <= now && guard < 1000) {
            c.add(Calendar.DAY_OF_YEAR, stepDays)
            if (repeat == Reminder.REPEAT_WEEKDAYS) {
                while (c.get(Calendar.DAY_OF_WEEK) == Calendar.SATURDAY ||
                    c.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
                ) {
                    c.add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            guard++
        }
        return c.timeInMillis
    }
}
