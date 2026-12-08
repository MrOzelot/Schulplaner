package de.mrozelot.schulplaner.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import de.mrozelot.schulplaner.App
import de.mrozelot.schulplaner.data.Entry
import de.mrozelot.schulplaner.domain.ReminderPlan
import java.time.LocalDateTime
import java.time.ZoneId

/** Plant die Erinnerungen über den AlarmManager. Pro Eintrag höchstens 3 Alarme (Index 0–2). */
object AlarmScheduler {
    private const val MAX_PER_ENTRY = 3

    private fun requestCode(entryId: Long, index: Int): Int = (entryId * 10 + index).toInt()

    private fun pending(context: Context, entryId: Long, index: Int, create: Boolean): PendingIntent? {
        val i = Intent(context, ReminderReceiver::class.java)
            .putExtra(ReminderReceiver.EXTRA_ID, entryId)
            .putExtra(ReminderReceiver.EXTRA_INDEX, index)
        val flags = PendingIntent.FLAG_IMMUTABLE or if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE
        return PendingIntent.getBroadcast(context, requestCode(entryId, index), i, flags)
    }

    private fun morningPending(context: Context): PendingIntent {
        val i = Intent(context, ReminderReceiver::class.java).putExtra(ReminderReceiver.EXTRA_MORNING, true)
        return PendingIntent.getBroadcast(context, Notifications.MORNING_ID, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun setAlarm(context: Context, at: LocalDateTime, pi: PendingIntent) {
        val am = context.getSystemService(AlarmManager::class.java)
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        }
    }

    fun cancel(context: Context, entryId: Long) {
        val am = context.getSystemService(AlarmManager::class.java)
        for (i in 0 until MAX_PER_ENTRY) {
            pending(context, entryId, i, create = false)?.let { am.cancel(it); it.cancel() }
        }
    }

    fun schedule(context: Context, entry: Entry) {
        cancel(context, entry.id)
        val settings = (context.applicationContext as App).settings.reminders
        ReminderPlan.times(entry, settings, LocalDateTime.now()).take(MAX_PER_ENTRY).forEachIndexed { index, at ->
            pending(context, entry.id, index, create = true)?.let { setAlarm(context, at, it) }
        }
    }

    fun scheduleMorning(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java)
        val pi = morningPending(context)
        am.cancel(pi)
        val settings = (context.applicationContext as App).settings.reminders
        ReminderPlan.nextMorning(settings, LocalDateTime.now())?.let { setAlarm(context, it, pi) }
    }

    /** Alle Erinnerungen neu planen (App-Start, Neustart, geänderte Einstellungen). */
    suspend fun rescheduleAll(context: Context) {
        val db = (context.applicationContext as App).db
        db.entries().list().forEach { if (it.done) cancel(context, it.id) else schedule(context, it) }
        scheduleMorning(context)
    }
}
