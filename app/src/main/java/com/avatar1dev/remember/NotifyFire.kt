package com.avatar1dev.remember

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

// Notification-only reminders: no call screen and no alarm sound loop, just a notification
// in the status bar with Done and Snooze 10 min. Tapping it opens the app.
object NotifyFire {
    const val EXTRA_AT = "at"
    const val EXTRA_STARRED = "starred"
    const val EXTRA_CATEGORY = "category"
    private const val CHANNEL_ID = "reminder_notify_v1"

    fun fire(context: Context, id: Long, fallbackTitle: String = "") {
        val now = System.currentTimeMillis()
        val found = ReminderStore.find(context, id) ?: return
        // Same bookkeeping as the call screen: move a repeating reminder to its next time,
        // remove a one-time reminder, and put the occurrence on today's stone in the Old Road.
        if (!ReminderFire.consume(context, id)) return
        val title = found.title.ifEmpty { fallbackTitle.ifEmpty { "Reminder" } }
        TrailStore.sync(context)
        val snoozed = found.snoozeAt > 0L
        val at = if (snoozed && TrailStore.epochDay(found.at) != TrailStore.today()) now else found.at
        TrailStore.logOccurrence(context, found, at)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm.getNotificationChannel(CHANNEL_ID) == null) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.channel_notify_name),
                NotificationManager.IMPORTANCE_HIGH
            )
            ch.description = context.getString(R.string.channel_notify_description)
            ch.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            nm.createNotificationChannel(ch)
        }

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val openIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
        val openPi = PendingIntent.getActivity(context, CallActivity.notifyId(id), openIntent, flags)

        val doneIntent = Intent(context, NotifyActionReceiver::class.java).apply {
            action = NotifyActionReceiver.ACTION_DONE
            putExtra(CallActivity.EXTRA_ID, id)
            putExtra(CallActivity.EXTRA_TITLE, title)
        }
        val donePi = PendingIntent.getBroadcast(context, CallActivity.actionCode(id, 3), doneIntent, flags)

        val snoozeIntent = Intent(context, NotifyActionReceiver::class.java).apply {
            action = NotifyActionReceiver.ACTION_SNOOZE
            putExtra(CallActivity.EXTRA_ID, id)
            putExtra(CallActivity.EXTRA_TITLE, title)
            putExtra(EXTRA_AT, found.at)
            putExtra(EXTRA_STARRED, found.starred)
            putExtra(EXTRA_CATEGORY, found.category)
        }
        val snoozePi = PendingIntent.getBroadcast(context, CallActivity.actionCode(id, 4), snoozeIntent, flags)

        val text = context.getString(R.string.notify_text)
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_reminder_call)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openPi)
            .addAction(0, context.getString(R.string.action_snooze_10), snoozePi)
            .addAction(0, context.getString(R.string.action_done), donePi)
            .build()
        try {
            nm.notify(CallActivity.notifyId(id), notif)
        } catch (_: SecurityException) {
        }
    }

    fun cancel(context: Context, id: Long) {
        try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.cancel(CallActivity.notifyId(id))
        } catch (_: Exception) {
        }
    }
}
