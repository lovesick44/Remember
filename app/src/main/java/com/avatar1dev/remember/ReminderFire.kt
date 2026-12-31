package com.avatar1dev.remember

import android.content.Context

// Called when a reminder fires. Returns false when the reminder was already handled.
object ReminderFire {
    const val SNOOZE_MILLIS = 10 * 60 * 1000L

    fun consume(context: Context, id: Long): Boolean {
        val found = ReminderStore.find(context, id) ?: return false
        val now = System.currentTimeMillis()

        // Snooze wake-up: the reminder rings again 10 minutes later,
        // then goes back to its normal schedule.
        if (found.snoozeAt > 0L) {
            val cleared = found.copy(snoozeAt = 0L)
            if (cleared.repeat != Reminder.REPEAT_NONE) {
                ReminderStore.update(context, cleared)
                if (cleared.at > now) AlarmScheduler.schedule(context, cleared)
            } else {
                ReminderStore.remove(context, cleared.id)
            }
            return true
        }

        if (found.at > now + 60_000L) return false
        if (found.repeat != Reminder.REPEAT_NONE) {
            // Move a repeating reminder to its next time.
            val updated = found.copy(at = Repeats.nextAt(found.at, found.repeat, now, found.timesPerDay))
            ReminderStore.update(context, updated)
            AlarmScheduler.schedule(context, updated)
        } else {
            ReminderStore.remove(context, id)
        }
        return true
    }

    // Snooze rings the same reminder again in 10 minutes instead of adding a new one.
    // `base` is the reminder as it rang (needed to put a one-time reminder back, because consume() removed it).
    fun snooze(context: Context, id: Long, base: Reminder?) {
        val snoozeAt = System.currentTimeMillis() + SNOOZE_MILLIS
        val current = ReminderStore.find(context, id)
        if (current != null) {
            // Repeating reminder: consume() moved it to its next regular time.
            // Keep that time and ring again at snoozeAt first.
            val updated = current.copy(snoozeAt = snoozeAt)
            ReminderStore.update(context, updated)
            AlarmScheduler.schedule(context, updated)
        } else {
            // One-time reminder was removed when it fired. Put it back with the same id and snooze it.
            val restored = Reminder(
                id = id,
                title = base?.title ?: "Reminder",
                at = base?.at ?: System.currentTimeMillis(),
                repeat = Reminder.REPEAT_NONE,
                enabled = true,
                starred = base?.starred ?: false,
                category = base?.category ?: "General",
                alertType = base?.alertType ?: Reminder.ALERT_CALL,
                snoozeAt = snoozeAt,
                note = base?.note ?: ""
            )
            ReminderStore.put(context, restored)
            AlarmScheduler.schedule(context, restored)
        }
    }
}
