package com.avatar1dev.remember

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(CallActivity.EXTRA_ID, 0L)
        val title = intent.getStringExtra(CallActivity.EXTRA_TITLE) ?: "Reminder"
        val alertType = ReminderStore.find(context, id)?.alertType ?: Reminder.ALERT_CALL
        // Notify-only reminders stay in the status bar: no call screen, no alarm screen.
        if (alertType == Reminder.ALERT_NOTIFY) {
            NotifyFire.fire(context, id, title)
            return
        }
        CallActivity.start(context, id, title, alertType)
    }
}
