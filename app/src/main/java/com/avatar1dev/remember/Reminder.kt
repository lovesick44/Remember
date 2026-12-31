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
    val note: String = "",
    // Only used with REPEAT_DAILY_TIMES: how many times a day (2..6), evenly spaced from `at`.
    val timesPerDay: Int = 0
) {
    companion object {
        const val REPEAT_NONE = 0
        const val REPEAT_DAILY = 1
        const val REPEAT_WEEKDAYS = 2
        const val REPEAT_WEEKLY = 3
        // Rings every day, timesPerDay times, evenly spaced from the reminder's time.
        const val REPEAT_DAILY_TIMES = 4
        const val ALERT_CALL = "call"
        const val ALERT_ALARM = "alarm"
        const val ALERT_NOTIFY = "notify"
    }
}

object Repeats {
    // The four basic choices in the sheet (Times a day is offered separately).
    val all = listOf(
        Reminder.REPEAT_NONE,
        Reminder.REPEAT_DAILY,
        Reminder.REPEAT_WEEKDAYS,
        Reminder.REPEAT_WEEKLY
    )

    // Choices for "Times a day".
    val timesChoices = listOf(2, 3, 4, 6)

    fun timesText(times: Int): String {
        val n = times.coerceIn(2, 6)
        return if (n == 2) "Twice a day" else "$n times a day"
    }

    fun label(repeat: Int, timesPerDay: Int = 0): String = when (repeat) {
        Reminder.REPEAT_DAILY -> "Every day"
        Reminder.REPEAT_WEEKDAYS -> "Weekdays (Mon-Fri)"
        Reminder.REPEAT_WEEKLY -> "Every week"
        Reminder.REPEAT_DAILY_TIMES -> timesText(timesPerDay)
        else -> "Once"
    }

    fun shortLabel(repeat: Int, timesPerDay: Int = 0): String = when (repeat) {
        Reminder.REPEAT_DAILY -> "Daily"
        Reminder.REPEAT_WEEKDAYS -> "Weekdays"
        Reminder.REPEAT_WEEKLY -> "Weekly"
        Reminder.REPEAT_DAILY_TIMES -> timesText(timesPerDay)
        else -> ""
    }

    // Return the next time for this repeat rule after now.
    // `at` must be the time of the first occurrence (and its day for daily/weekly rules).
    fun nextAt(at: Long, repeat: Int, now: Long = System.currentTimeMillis(), timesPerDay: Int = 0): Long {
        if (repeat == Reminder.REPEAT_NONE) return at
        if (repeat == Reminder.REPEAT_DAILY_TIMES) {
            // Evenly spaced through the day, starting from the reminder's own time.
            val n = if (timesPerDay in 2..12) timesPerDay else 2
            val stepMs = (24L * 60L * 60_000L) / n
            var t = at
            var guard = 0
            while (t <= now && guard < 1000) {
                t += stepMs
                guard++
            }
            return t
        }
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
