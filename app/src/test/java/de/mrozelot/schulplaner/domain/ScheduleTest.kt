package de.mrozelot.schulplaner.domain

import de.mrozelot.schulplaner.data.Entry
import de.mrozelot.schulplaner.data.Lesson
import de.mrozelot.schulplaner.data.LessonChange
import de.mrozelot.schulplaner.data.PeriodTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ScheduleTest {
    private val MATHE = 1L
    private val DEUTSCH = 2L
    private val ENGLISCH = 3L

    // 1: 8:00-8:45, 2: 8:50-9:35, 3: 9:55-10:40
    private val times = listOf(
        PeriodTime(1, 8 * 60, 8 * 60 + 45),
        PeriodTime(2, 8 * 60 + 50, 9 * 60 + 35),
        PeriodTime(3, 9 * 60 + 55, 10 * 60 + 40),
    )

    // Dienstag (2): Deutsch, Mathe, Englisch; Donnerstag (4): 3. Stunde Mathe
    private val lessons = listOf(
        Lesson(weekday = 2, period = 1, subjectId = DEUTSCH),
        Lesson(weekday = 2, period = 2, subjectId = MATHE),
        Lesson(weekday = 2, period = 3, subjectId = ENGLISCH),
        Lesson(weekday = 4, period = 3, subjectId = MATHE),
    )

    private val tuesday = LocalDate.of(2026, 12, 8)
    private val thursday = LocalDate.of(2026, 12, 10)

    private fun at(date: LocalDate, h: Int, m: Int) = LocalDateTime.of(date, java.time.LocalTime.of(h, m))

    @Test
    fun detect_duringLesson_returnsThatSubject() {
        assertEquals(MATHE, Schedule.detectSubject(at(tuesday, 9, 0), lessons, times))
    }

    @Test
    fun detect_inBreakAfterLesson_returnsFinishedSubject() {
        assertEquals(MATHE, Schedule.detectSubject(at(tuesday, 9, 45), lessons, times))
    }

    @Test
    fun detect_tenMinutesAfterLastLesson_returnsLastSubject() {
        assertEquals(ENGLISCH, Schedule.detectSubject(at(tuesday, 10, 50), lessons, times))
    }

    @Test
    fun detect_elevenMinutesAfterLastLesson_returnsNull() {
        assertNull(Schedule.detectSubject(at(tuesday, 10, 51), lessons, times))
    }

    @Test
    fun detect_withoutTimes_returnsNull() {
        assertNull(Schedule.detectSubject(at(tuesday, 9, 0), lessons, emptyList()))
    }

    @Test
    fun detect_onWeekend_returnsNull() {
        assertNull(Schedule.detectSubject(at(LocalDate.of(2026, 12, 12), 9, 0), lessons, times))
    }

    @Test
    fun detect_replacedLesson_returnsNewSubject() {
        val change = LessonChange(date = tuesday.toEpochDay(), period = 2, cancelled = false, newSubjectId = ENGLISCH)
        assertEquals(ENGLISCH, Schedule.detectSubject(at(tuesday, 9, 0), lessons, times, listOf(change)))
    }

    @Test
    fun nextLesson_skipsCurrentLessonAndFindsThursday() {
        assertEquals(thursday, Schedule.nextLessonDate(MATHE, at(tuesday, 9, 0), lessons, times))
    }

    @Test
    fun nextLesson_laterTodayCountsWhenNotStarted() {
        assertEquals(tuesday, Schedule.nextLessonDate(MATHE, at(tuesday, 7, 30), lessons, times))
    }

    @Test
    fun nextLesson_skipsCancelledLesson() {
        val cancel = LessonChange(date = thursday.toEpochDay(), period = 3, cancelled = true)
        assertEquals(tuesday.plusWeeks(1), Schedule.nextLessonDate(MATHE, at(tuesday, 9, 0), lessons, times, listOf(cancel)))
    }

    @Test
    fun nextLesson_unknownSubject_returnsNull() {
        assertNull(Schedule.nextLessonDate(99L, at(tuesday, 9, 0), lessons, times))
    }

    @Test
    fun shift_movesHomeworkDueOnCancelledDayToNextLesson() {
        val hw = Entry(id = 5, subjectId = MATHE, title = "S. 42", dueDate = thursday.toEpochDay())
        val cancel = LessonChange(date = thursday.toEpochDay(), period = 3, cancelled = true)
        val moved = Schedule.shiftForCancellation(listOf(hw), MATHE, thursday, lessons, times, listOf(cancel))
        assertEquals(listOf(hw.copy(dueDate = tuesday.plusWeeks(1).toEpochDay())), moved)
    }

    @Test
    fun shift_doubleLessonOnlyOneCancelled_keepsDate() {
        val doubles = lessons + Lesson(weekday = 4, period = 2, subjectId = MATHE)
        val hw = Entry(id = 5, subjectId = MATHE, title = "S. 42", dueDate = thursday.toEpochDay())
        val cancel = LessonChange(date = thursday.toEpochDay(), period = 3, cancelled = true)
        assertEquals(emptyList<Entry>(), Schedule.shiftForCancellation(listOf(hw), MATHE, thursday, doubles, times, listOf(cancel)))
    }

    @Test
    fun shift_ignoresExamsDoneAndOtherSubjects() {
        val cancel = LessonChange(date = thursday.toEpochDay(), period = 3, cancelled = true)
        val list = listOf(
            Entry(id = 1, subjectId = MATHE, title = "Klausur", dueDate = thursday.toEpochDay(), isExam = true),
            Entry(id = 2, subjectId = MATHE, title = "erledigt", dueDate = thursday.toEpochDay(), done = true),
            Entry(id = 3, subjectId = DEUTSCH, title = "anders", dueDate = thursday.toEpochDay()),
        )
        assertEquals(emptyList<Entry>(), Schedule.shiftForCancellation(list, MATHE, thursday, lessons, times, listOf(cancel)))
    }

    @Test
    fun effectiveSubject_cancelledIsNull() {
        val cancel = LessonChange(date = tuesday.toEpochDay(), period = 1, cancelled = true)
        assertNull(Schedule.effectiveSubject(tuesday, 1, lessons, listOf(cancel)))
        assertEquals(DEUTSCH, Schedule.effectiveSubject(tuesday, 1, lessons, emptyList()))
    }
}
