package de.mrozelot.schulplaner.domain

import de.mrozelot.schulplaner.data.Entry
import de.mrozelot.schulplaner.data.Lesson
import de.mrozelot.schulplaner.data.LessonChange
import de.mrozelot.schulplaner.data.PeriodTime
import java.time.LocalDate
import java.time.LocalDateTime

object Schedule {
    /** Minuten nach Stundenende, in denen das gerade beendete Fach noch vorausgewählt wird. */
    const val GRACE_MINUTES = 10

    /** Wie weit „nächste Stunde“ höchstens in die Zukunft sucht. */
    private const val SEARCH_DAYS = 42

    fun changeAt(date: LocalDate, period: Int, changes: List<LessonChange>): LessonChange? =
        changes.lastOrNull { it.date == date.toEpochDay() && it.period == period }

    fun regularSubject(date: LocalDate, period: Int, lessons: List<Lesson>): Long? {
        val wd = date.dayOfWeek.value
        return lessons.firstOrNull { it.weekday == wd && it.period == period }?.subjectId
    }

    /** Fach, das an diesem Datum in dieser Stunde tatsächlich stattfindet (null = frei oder Ausfall). */
    fun effectiveSubject(date: LocalDate, period: Int, lessons: List<Lesson>, changes: List<LessonChange>): Long? {
        val change = changeAt(date, period, changes)
        if (change != null) return if (change.cancelled) null else change.newSubjectId
        return regularSubject(date, period, lessons)
    }

    /** Alle Stundennummern, die im Plan vorkommen (aus Zeiten und Stunden), aufsteigend. */
    fun periods(lessons: List<Lesson>, times: List<PeriodTime>): List<Int> =
        (times.map { it.period } + lessons.map { it.period }).distinct().sorted()

    fun detectSubject(
        now: LocalDateTime,
        lessons: List<Lesson>,
        times: List<PeriodTime>,
        changes: List<LessonChange> = emptyList(),
    ): Long? = detectPeriod(now, times)?.let { effectiveSubject(now.toLocalDate(), it, lessons, changes) }

    /** Stunde, deren Fach beim Eintragen vorausgewählt wird, oder null. */
    fun detectPeriod(now: LocalDateTime, times: List<PeriodTime>): Int? {
        if (now.dayOfWeek.value > 5 || times.isEmpty()) return null
        val m = now.hour * 60 + now.minute
        val sorted = times.sortedBy { it.startMin }
        sorted.firstOrNull { m >= it.startMin && m < it.endMin }?.let { return it.period }
        val finished = sorted.lastOrNull { it.endMin <= m } ?: return null
        val next = sorted.firstOrNull { it.startMin >= finished.endMin && it.period != finished.period }
        val inBreak = next != null && m < next.startMin
        return if (inBreak || m - finished.endMin <= GRACE_MINUTES) finished.period else null
    }

    /** Stunde, die gerade läuft (ohne Nachlauf), oder null. */
    fun currentPeriod(now: LocalDateTime, times: List<PeriodTime>): Int? {
        val m = now.hour * 60 + now.minute
        return times.firstOrNull { m >= it.startMin && m < it.endMin }?.period
    }

    /**
     * Datum der nächsten Stunde dieses Fachs nach [from]. Heute zählen nur Stunden, die noch nicht begonnen haben;
     * ohne Zeiten wird ab morgen gesucht.
     */
    fun nextLessonDate(
        subjectId: Long,
        from: LocalDateTime,
        lessons: List<Lesson>,
        times: List<PeriodTime>,
        changes: List<LessonChange> = emptyList(),
    ): LocalDate? {
        val periods = periods(lessons, times)
        val startOf = times.associate { it.period to it.startMin }
        val nowMin = from.hour * 60 + from.minute
        for (offset in 0..SEARCH_DAYS) {
            val date = from.toLocalDate().plusDays(offset.toLong())
            if (date.dayOfWeek.value > 5) continue
            for (p in periods) {
                if (offset == 0) {
                    val start = startOf[p] ?: continue
                    if (start <= nowMin) continue
                }
                if (effectiveSubject(date, p, lessons, changes) == subjectId) return date
            }
        }
        return null
    }

    /**
     * Nach einem Ausfall: Hausaufgaben des Fachs, die an [date] fällig waren, wandern zur nächsten Stunde –
     * aber nur, wenn das Fach an diesem Tag gar nicht mehr stattfindet. Gibt nur die geänderten Einträge zurück.
     */
    fun shiftForCancellation(
        entries: List<Entry>,
        subjectId: Long,
        date: LocalDate,
        lessons: List<Lesson>,
        times: List<PeriodTime>,
        changes: List<LessonChange>,
    ): List<Entry> {
        val stillToday = periods(lessons, times).any { effectiveSubject(date, it, lessons, changes) == subjectId }
        if (stillToday) return emptyList()
        val affected = entries.filter { !it.done && !it.isExam && it.subjectId == subjectId && it.dueDate == date.toEpochDay() }
        if (affected.isEmpty()) return emptyList()
        val next = nextLessonDate(subjectId, date.atTime(23, 59), lessons, times, changes) ?: return emptyList()
        return affected.map { it.copy(dueDate = next.toEpochDay()) }
    }
}
