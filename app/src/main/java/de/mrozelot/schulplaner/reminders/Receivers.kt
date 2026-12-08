package de.mrozelot.schulplaner.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import de.mrozelot.schulplaner.App
import de.mrozelot.schulplaner.domain.Dates
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

private val receiverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

private fun BroadcastReceiver.runAsync(block: suspend () -> Unit) {
    val pending = goAsync()
    receiverScope.launch {
        try {
            block()
        } finally {
            pending.finish()
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    companion object {
        const val EXTRA_ID = "entryId"
        const val EXTRA_INDEX = "index"
        const val EXTRA_MORNING = "morning"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as App
        runAsync {
            val today = LocalDate.now()
            val subjects = app.db.subjects().list().associateBy { it.id }
            if (intent.getBooleanExtra(EXTRA_MORNING, false)) {
                val due = app.db.entries().list().filter { !it.done && !it.isExam && it.dueDate <= today.toEpochDay() }
                val exams = app.db.entries().list().filter { !it.done && it.isExam && it.dueDate == today.toEpochDay() }
                if (due.isNotEmpty() || exams.isNotEmpty()) {
                    val lines = exams.map { "Klausur: ${subjects[it.subjectId]?.name ?: ""} ${it.title}".trim() } +
                        due.map { "${subjects[it.subjectId]?.name ?: "Aufgabe"}: ${it.title}" }
                    Notifications.showSimple(context, Notifications.MORNING_ID, "Heute: ${lines.size} Einträge", lines.joinToString("\n"))
                }
                AlarmScheduler.scheduleMorning(context)
                return@runAsync
            }
            val id = intent.getLongExtra(EXTRA_ID, -1)
            val entry = app.db.entries().get(id) ?: return@runAsync
            if (entry.done) return@runAsync
            val subject = subjects[entry.subjectId]?.name
            val dueDate = LocalDate.ofEpochDay(entry.dueDate)
            val rel = Dates.relative(dueDate, today)
            if (entry.isExam) {
                val title = if (subject != null) "$subject-Klausur $rel" else "Klausur $rel"
                val text = listOf(entry.title, Dates.short(dueDate)).filter { it.isNotBlank() }.joinToString(" · ")
                Notifications.showSimple(context, entry.id.toInt(), title, text)
            } else {
                val dayWord = rel.replaceFirstChar { it.uppercase() }
                val title = if (subject != null) "$dayWord fällig: $subject" else "$dayWord fällig"
                Notifications.showHomework(context, entry.id, title, entry.title)
            }
        }
    }
}

class DoneReceiver : BroadcastReceiver() {
    companion object {
        const val EXTRA_ID = "entryId"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as App
        val id = intent.getLongExtra(EXTRA_ID, -1)
        runAsync {
            val entry = app.db.entries().get(id) ?: return@runAsync
            app.db.entries().setDone(id, true, System.currentTimeMillis())
            AlarmScheduler.cancel(context, id)
            val subject = app.db.subjects().list().firstOrNull { it.id == entry.subjectId }?.name ?: ""
            Notifications.showSimple(context, id.toInt(), "Abgehakt: ${entry.title}", subject.ifBlank { "Erledigt" }, timeoutMs = 4000)
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        runAsync { AlarmScheduler.rescheduleAll(context) }
    }
}
