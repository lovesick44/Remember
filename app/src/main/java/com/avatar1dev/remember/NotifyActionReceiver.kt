package com.avatar1dev.remember

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

// Handles the Done and Snooze buttons of a Notify-only reminder.
class NotifyActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(CallActivity.EXTRA_ID, 0L)
        if (id == 0L) return
        val title = intent.getStringExtra(CallActivity.EXTRA_TITLE) ?: ""
        when (intent.action) {
            ACTION_DONE -> {
                NotifyFire.cancel(context, id)
                TrailStore.markDone(context, id, TrailStore.HOW_BUTTON, title, 0L)
            }
            ACTION_SNOOZE -> {
                NotifyFire.cancel(context, id)
                TrailStore.markMissed(context, id)
                // The reminder was already consumed when it fired, so rebuild it to snooze it.
                val base = Reminder(
                    id = id,
                    title = title.ifEmpty { "Reminder" },
                    at = intent.getLongExtra(NotifyFire.EXTRA_AT, System.currentTimeMillis()),
                    repeat = Reminder.REPEAT_NONE,
                    enabled = true,
                    starred = intent.getBooleanExtra(NotifyFire.EXTRA_STARRED, false),
                    category = intent.getStringExtra(NotifyFire.EXTRA_CATEGORY) ?: "General",
                    alertType = Reminder.ALERT_NOTIFY
                )
                ReminderFire.snooze(context, id, base)
            }
        }
    }

    companion object {
        const val ACTION_DONE = "com.avatar1dev.remember.NOTIFY_DONE"
        const val ACTION_SNOOZE = "com.avatar1dev.remember.NOTIFY_SNOOZE"
    }
}
