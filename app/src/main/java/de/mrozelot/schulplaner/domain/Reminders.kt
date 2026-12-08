package de.mrozelot.schulplaner.domain

import de.mrozelot.schulplaner.data.Entry
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

data class ReminderSettings(
    val homeworkEnabled: Boolean = true,
    val homeworkMinutes: Int = 16 * 60,
    val examWeek: Boolean = false,
    val exam3Days: Boolean = true,
    val exam1Day: Boolean = true,
    val examMinutes: Int = 17 * 60,
    val morningEnabled: Boolean = false,
    val morningMinutes: Int = 7 * 60,
)

object ReminderPlan {
    /** Zeitpunkte aller Erinnerungen für einen Eintrag, nur zukünftige, aufsteigend. */
    fun times(entry: Entry, s: ReminderSettings, now: LocalDateTime): List<LocalDateTime> {
        if (entry.done || !entry.remind) return emptyList()
        val due = LocalDate.ofEpochDay(entry.dueDate)
        val list = if (entry.isExam) {
            val t = LocalTime.of(s.examMinutes / 60, s.examMinutes % 60)
            listOf(7L to s.examWeek, 3L to s.exam3Days, 1L to s.exam1Day)
                .filter { it.second }
                .map { due.minusDays(it.first).atTime(t) }
        } else if (s.homeworkEnabled) {
            listOf(due.minusDays(1).atTime(LocalTime.of(s.homeworkMinutes / 60, s.homeworkMinutes % 60)))
        } else {
            emptyList()
        }
        return list.filter { it.isAfter(now) }.sorted()
    }

    /** Nächster Zeitpunkt der Tagesübersicht (Mo–Fr) nach [now], oder null wenn aus. */
    fun nextMorning(s: ReminderSettings, now: LocalDateTime): LocalDateTime? {
        if (!s.morningEnabled) return null
        val t = LocalTime.of(s.morningMinutes / 60, s.morningMinutes % 60)
        var d = now.toLocalDate()
        repeat(8) {
            val candidate = d.atTime(t)
            if (d.dayOfWeek.value <= 5 && candidate.isAfter(now)) return candidate
            d = d.plusDays(1)
        }
        return null
    }
}
