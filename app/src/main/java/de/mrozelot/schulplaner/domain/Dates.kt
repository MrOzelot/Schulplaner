package de.mrozelot.schulplaner.domain

import java.time.LocalDate
import java.time.temporal.IsoFields

object Dates {
    val weekdayShort = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")
    val weekdayLong = listOf("Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag", "Sonntag")
    private val monthShort = listOf("Jan.", "Feb.", "März", "Apr.", "Mai", "Juni", "Juli", "Aug.", "Sept.", "Okt.", "Nov.", "Dez.")
    private val monthLong = listOf("Januar", "Februar", "März", "April", "Mai", "Juni", "Juli", "August", "September", "Oktober", "November", "Dezember")

    fun isoWeek(date: LocalDate): Int = date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)

    /** „Di, 8. Dez.“ */
    fun short(date: LocalDate): String =
        "${weekdayShort[date.dayOfWeek.value - 1]}, ${date.dayOfMonth}. ${monthShort[date.monthValue - 1]}"

    /** „Dienstag, 8. Dezember“ */
    fun long(date: LocalDate): String =
        "${weekdayLong[date.dayOfWeek.value - 1]}, ${date.dayOfMonth}. ${monthLong[date.monthValue - 1]}"

    /** „9:05“ aus Minuten seit Mitternacht. */
    fun time(minutes: Int): String = "${minutes / 60}:${(minutes % 60).toString().padStart(2, '0')}"

    fun weekdayShort(date: LocalDate): String = weekdayShort[date.dayOfWeek.value - 1]

    /** Montag der Woche von [date]. */
    fun monday(date: LocalDate): LocalDate = date.minusDays((date.dayOfWeek.value - 1).toLong())

    /** „heute“, „morgen“, „in 3 Tagen“, „vor 2 Tagen“. */
    fun relative(date: LocalDate, today: LocalDate): String {
        val d = date.toEpochDay() - today.toEpochDay()
        return when {
            d == 0L -> "heute"
            d == 1L -> "morgen"
            d == -1L -> "gestern"
            d > 1 -> "in $d Tagen"
            else -> "vor ${-d} Tagen"
        }
    }
}
