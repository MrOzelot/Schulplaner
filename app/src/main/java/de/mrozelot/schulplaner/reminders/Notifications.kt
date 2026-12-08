package de.mrozelot.schulplaner.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import de.mrozelot.schulplaner.MainActivity
import de.mrozelot.schulplaner.R

object Notifications {
    const val CHANNEL = "erinnerungen"
    const val MORNING_ID = 999_999

    fun createChannel(context: Context) {
        val ch = NotificationChannel(CHANNEL, "Erinnerungen", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Hausaufgaben, Klausuren und Tagesübersicht"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun openIntent(context: Context, requestCode: Int): PendingIntent {
        val i = Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        return PendingIntent.getActivity(context, requestCode, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    fun base(context: Context, id: Int): NotificationCompat.Builder =
        NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_check)
            .setColor(0xFF111111.toInt())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openIntent(context, id))

    /** Hausaufgaben-Erinnerung mit „Erledigt“ und „Öffnen“. */
    fun showHomework(context: Context, entryId: Long, title: String, text: String) {
        if (!canPost(context)) return
        val id = entryId.toInt()
        val done = PendingIntent.getBroadcast(
            context,
            id,
            Intent(context, DoneReceiver::class.java).putExtra(DoneReceiver.EXTRA_ID, entryId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = base(context, id)
            .setContentTitle(title)
            .setContentText(text)
            .addAction(0, "✓ Erledigt", done)
            .addAction(0, "Öffnen", openIntent(context, id + 500_000))
            .build()
        post(context, id, n)
    }

    fun showSimple(context: Context, id: Int, title: String, text: String, timeoutMs: Long? = null) {
        if (!canPost(context)) return
        val b = base(context, id).setContentTitle(title).setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        if (timeoutMs != null) b.setTimeoutAfter(timeoutMs)
        post(context, id, b.build())
    }

    @Suppress("MissingPermission")
    private fun post(context: Context, id: Int, n: android.app.Notification) {
        try {
            NotificationManagerCompat.from(context).notify(id, n)
        } catch (_: SecurityException) {
        }
    }

    fun cancel(context: Context, id: Int) = NotificationManagerCompat.from(context).cancel(id)
}
