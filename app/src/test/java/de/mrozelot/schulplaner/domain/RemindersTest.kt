package de.mrozelot.schulplaner.domain

import de.mrozelot.schulplaner.data.Entry
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class RemindersTest {
    private val due = LocalDate.of(2026, 12, 10)
    private val s = ReminderSettings()

    @Test
    fun homework_remindsDayBeforeAt16() {
        val e = Entry(subjectId = 1, title = "x", dueDate = due.toEpochDay())
        val now = LocalDateTime.of(2026, 12, 8, 12, 0)
        assertEquals(listOf(LocalDateTime.of(due.minusDays(1), LocalTime.of(16, 0))), ReminderPlan.times(e, s, now))
    }

    @Test
    fun exam_defaultRemindsThreeAndOneDayBeforeAt17() {
        val e = Entry(subjectId = 1, title = "x", dueDate = due.toEpochDay(), isExam = true)
        val now = LocalDateTime.of(2026, 12, 1, 12, 0)
        assertEquals(
            listOf(
                LocalDateTime.of(due.minusDays(3), LocalTime.of(17, 0)),
                LocalDateTime.of(due.minusDays(1), LocalTime.of(17, 0)),
            ),
            ReminderPlan.times(e, s, now),
        )
    }

    @Test
    fun pastTimes_areDropped() {
        val e = Entry(subjectId = 1, title = "x", dueDate = due.toEpochDay())
        val now = LocalDateTime.of(2026, 12, 9, 18, 0)
        assertEquals(emptyList<LocalDateTime>(), ReminderPlan.times(e, s, now))
    }

    @Test
    fun doneOrMuted_noReminders() {
        val now = LocalDateTime.of(2026, 12, 1, 12, 0)
        assertEquals(emptyList<LocalDateTime>(), ReminderPlan.times(Entry(subjectId = 1, title = "x", dueDate = due.toEpochDay(), done = true), s, now))
        assertEquals(emptyList<LocalDateTime>(), ReminderPlan.times(Entry(subjectId = 1, title = "x", dueDate = due.toEpochDay(), remind = false), s, now))
    }

    @Test
    fun isoWeek_dec8_2026_is50() {
        assertEquals(50, Dates.isoWeek(LocalDate.of(2026, 12, 8)))
    }

    @Test
    fun germanFormats() {
        assertEquals("Di, 8. Dez.", Dates.short(LocalDate.of(2026, 12, 8)))
        assertEquals("Dienstag, 8. Dezember", Dates.long(LocalDate.of(2026, 12, 8)))
        assertEquals("9:05", Dates.time(9 * 60 + 5))
    }
}
