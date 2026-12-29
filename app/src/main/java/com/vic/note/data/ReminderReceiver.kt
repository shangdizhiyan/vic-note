package com.vic.note.data

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.vic.note.MainActivity
import com.vic.note.R
import com.vic.note.model.CapsuleNote

object ReminderScheduler {

    const val EXTRA_NOTE_ID = "extra_reminder_note_id"
    const val EXTRA_NOTE_TITLE = "extra_reminder_note_title"
    const val CHANNEL_ID = "vic_note_reminders"

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Vic Note 胶囊提醒",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "笔记定时备忘与任务闹钟通知"
        }
        manager.createNotificationChannel(channel)
    }

    fun schedule(context: Context, noteId: String, title: String, triggerAtMillis: Long) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_NOTE_ID, noteId)
            putExtra(EXTRA_NOTE_TITLE, title.ifBlank { "未命名胶囊笔记" })
        }
        val pending = PendingIntent.getBroadcast(
            context,
            noteId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pending)
        }
    }

    fun cancel(context: Context, noteId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context,
            noteId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching { alarmManager.cancel(pending) }
    }

    fun rescheduleActiveReminders(context: Context, notes: List<CapsuleNote>, nowMillis: Long = System.currentTimeMillis()): Int {
        var count = 0
        notes.forEach { note ->
            val rem = note.reminderAtMillis
            if (!note.isTrashed && rem != null && rem > nowMillis) {
                schedule(context, note.id, note.title, rem)
                count++
            }
        }
        return count
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ReminderScheduler.ensureChannel(context)
        val noteId = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE_ID).orEmpty()
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE_TITLE) ?: "胶囊定时提醒"

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(ReminderScheduler.EXTRA_NOTE_ID, noteId)
        }
        val contentPending = PendingIntent.getActivity(
            context,
            noteId.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_dragon_ball)
            .setContentTitle("🐉 Vic Note 胶囊提醒")
            .setContentText(title)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPending)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching { manager.notify(noteId.hashCode(), notification) }
    }
}

/**
 * Restores pending AlarmManager note reminders after device reboot or app update.
 */
class BootReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pendingResult = goAsync()
        Thread {
            try {
                val repo = CapsuleRepository(context.applicationContext)
                val notes = repo.loadAllNotesBlocking()
                ReminderScheduler.rescheduleActiveReminders(context.applicationContext, notes)
            } finally {
                pendingResult.finish()
            }
        }.start()
    }
}
