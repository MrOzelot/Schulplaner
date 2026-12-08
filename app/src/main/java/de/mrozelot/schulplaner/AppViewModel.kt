package de.mrozelot.schulplaner

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import de.mrozelot.schulplaner.data.Entry
import de.mrozelot.schulplaner.data.Lesson
import de.mrozelot.schulplaner.data.LessonChange
import de.mrozelot.schulplaner.data.PeriodTime
import de.mrozelot.schulplaner.data.QuickLink
import de.mrozelot.schulplaner.data.Subject
import de.mrozelot.schulplaner.domain.ReminderSettings
import de.mrozelot.schulplaner.domain.Schedule
import de.mrozelot.schulplaner.gemini.RecognizedTimetable
import de.mrozelot.schulplaner.reminders.AlarmScheduler
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/** Was zum Rückgängigmachen einer Stundenänderung nötig ist. */
data class ChangeUndo(
    val date: LocalDate,
    val period: Int,
    val previous: LessonChange?,
    val movedOriginals: List<Entry>,
)

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as App
    private val db = app.db
    private val prefs = app.settings

    private fun <T> kotlinx.coroutines.flow.Flow<List<T>>.state(): StateFlow<List<T>> =
        stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val subjects = db.subjects().all().state()
    val lessons = db.lessons().all().state()
    val times = db.times().all().state()
    val entries = db.entries().all().state()
    val changes = db.changes().all().state()
    val links = db.links().all().state()

    var reminderSettings by mutableStateOf(prefs.reminders)
        private set
    var onboardingDone by mutableStateOf(prefs.onboardingDone)
        private set
    var geminiKey by mutableStateOf(prefs.geminiKey)
        private set

    init {
        viewModelScope.launch { AlarmScheduler.rescheduleAll(app) }
    }

    fun updateReminders(s: ReminderSettings) {
        prefs.reminders = s
        reminderSettings = s
        viewModelScope.launch { AlarmScheduler.rescheduleAll(app) }
    }

    fun updateGeminiKey(key: String) {
        prefs.geminiKey = key
        geminiKey = key.trim()
    }

    fun finishOnboarding() {
        prefs.onboardingDone = true
        onboardingDone = true
    }

    // ---- Einträge

    fun saveEntry(entry: Entry) = viewModelScope.launch {
        val id = db.entries().save(entry)
        AlarmScheduler.schedule(app, entry.copy(id = id))
    }

    fun setDone(entry: Entry, done: Boolean) = viewModelScope.launch {
        db.entries().setDone(entry.id, done, if (done) System.currentTimeMillis() else null)
        if (done) AlarmScheduler.cancel(app, entry.id) else AlarmScheduler.schedule(app, entry.copy(done = false))
    }

    fun deleteEntry(entry: Entry) = viewModelScope.launch {
        AlarmScheduler.cancel(app, entry.id)
        db.entries().delete(entry)
    }

    // ---- Fächer

    fun saveSubject(subject: Subject) = viewModelScope.launch { db.subjects().save(subject) }

    suspend fun addSubject(name: String): Long = db.subjects().save(Subject(name = name.trim()))

    fun addSubjects(names: List<String>) = viewModelScope.launch {
        val existing = db.subjects().list().map { it.name.lowercase() }.toSet()
        names.map { it.trim() }.filter { it.isNotEmpty() && it.lowercase() !in existing }.distinct()
            .forEach { db.subjects().save(Subject(name = it)) }
    }

    fun deleteSubject(subject: Subject) = viewModelScope.launch {
        db.lessons().deleteForSubject(subject.id)
        db.subjects().delete(subject)
    }

    // ---- Stundenplan

    fun setLesson(weekday: Int, period: Int, subjectId: Long?, room: String?) = viewModelScope.launch {
        db.withTransaction {
            db.lessons().deleteAt(weekday, period)
            if (subjectId != null) {
                db.lessons().save(Lesson(weekday = weekday, period = period, subjectId = subjectId, room = room?.takeIf { it.isNotBlank() }))
            }
        }
    }

    fun setLessonRoom(lesson: Lesson, room: String) = viewModelScope.launch {
        db.lessons().save(lesson.copy(room = room.trim().takeIf { it.isNotEmpty() }))
    }

    fun saveTimes(list: List<PeriodTime>) = viewModelScope.launch {
        db.withTransaction {
            db.times().deleteAll()
            db.times().saveAll(list)
        }
    }

    suspend fun cancelLesson(date: LocalDate, period: Int): ChangeUndo {
        val before = db.changes().list()
        val previous = Schedule.changeAt(date, period, before)
        val subject = Schedule.effectiveSubject(date, period, lessons.value, before)
        db.changes().deleteAt(date.toEpochDay(), period)
        db.changes().save(LessonChange(date = date.toEpochDay(), period = period, cancelled = true))
        val after = db.changes().list()
        var originals = emptyList<Entry>()
        if (subject != null) {
            val all = db.entries().list()
            val moved = Schedule.shiftForCancellation(all, subject, date, db.lessons().list(), db.times().list(), after)
            originals = all.filter { e -> moved.any { it.id == e.id } }
            db.entries().saveAll(moved)
            moved.forEach { AlarmScheduler.schedule(app, it) }
        }
        return ChangeUndo(date, period, previous, originals)
    }

    suspend fun replaceLesson(date: LocalDate, period: Int, subjectId: Long): ChangeUndo {
        val previous = Schedule.changeAt(date, period, db.changes().list())
        db.changes().deleteAt(date.toEpochDay(), period)
        if (Schedule.regularSubject(date, period, lessons.value) != subjectId) {
            db.changes().save(LessonChange(date = date.toEpochDay(), period = period, cancelled = false, newSubjectId = subjectId))
        }
        return ChangeUndo(date, period, previous, emptyList())
    }

    fun undo(u: ChangeUndo) = viewModelScope.launch {
        db.changes().deleteAt(u.date.toEpochDay(), u.period)
        u.previous?.let { db.changes().save(it) }
        if (u.movedOriginals.isNotEmpty()) {
            db.entries().saveAll(u.movedOriginals)
            u.movedOriginals.forEach { AlarmScheduler.schedule(app, it) }
        }
    }

    fun clearChange(date: LocalDate, period: Int) = viewModelScope.launch {
        db.changes().deleteAt(date.toEpochDay(), period)
    }

    /** Übernimmt einen erkannten Stundenplan: Fächer anlegen, Stunden und Zeiten ersetzen. */
    fun importTimetable(rec: RecognizedTimetable) = viewModelScope.launch {
        db.withTransaction {
            val existing = db.subjects().list().associateBy { it.name.lowercase() }.toMutableMap()
            val byName = rec.lessons.filter { it.subject.isNotBlank() }.groupBy { it.subject.trim() }
            val ids = mutableMapOf<String, Long>()
            for ((name, list) in byName) {
                val teacher = list.map { it.teacher.trim() }.filter { it.isNotEmpty() }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: ""
                val room = list.map { it.room.trim() }.filter { it.isNotEmpty() }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key ?: ""
                val old = existing[name.lowercase()]
                val subject = if (old != null) {
                    old.copy(
                        teacherShort = old.teacherShort.ifBlank { teacher },
                        defaultRoom = old.defaultRoom.ifBlank { room },
                    )
                } else {
                    Subject(name = name, teacherShort = teacher, defaultRoom = room)
                }
                val id = db.subjects().save(subject)
                ids[name] = id
                existing[name.lowercase()] = subject.copy(id = id)
            }
            db.lessons().deleteAll()
            val lessonsToSave = rec.lessons.filter { it.subject.isNotBlank() && it.day in 1..5 }.map { l ->
                val subject = existing[l.subject.trim().lowercase()]
                val room = l.room.trim().takeIf { it.isNotEmpty() && it != subject?.defaultRoom }
                Lesson(weekday = l.day, period = l.period, subjectId = ids[l.subject.trim()] ?: 0, room = room)
            }.distinctBy { it.weekday to it.period }
            db.lessons().saveAll(lessonsToSave)
            if (rec.periods.isNotEmpty()) {
                db.times().deleteAll()
                db.times().saveAll(rec.periods.map { PeriodTime(it.period, it.startMin, it.endMin) }.distinctBy { it.period })
            }
        }
    }

    // ---- Links

    fun saveLink(link: QuickLink) = viewModelScope.launch {
        val sort = if (link.id == 0L) links.value.size else link.sort
        db.links().save(link.copy(sort = sort))
    }

    fun deleteLink(link: QuickLink) = viewModelScope.launch { db.links().delete(link) }
}
