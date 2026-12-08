package de.mrozelot.schulplaner.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Ein Schulfach. [color] ist ein Schlüssel aus der Fachfarben-Palette, null = Standard (schwarz). */
@Entity
data class Subject(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val color: String? = null,
    val teacherShort: String = "",
    val teacherName: String = "",
    val defaultRoom: String = "",
)

/** Eine Stunde im regulären Stundenplan. [weekday] 1 = Montag … 5 = Freitag. */
@Entity
data class Lesson(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val weekday: Int,
    val period: Int,
    val subjectId: Long,
    val room: String? = null,
)

/** Beginn und Ende einer Stunde in Minuten seit Mitternacht. */
@Entity
data class PeriodTime(
    @PrimaryKey val period: Int,
    val startMin: Int,
    val endMin: Int,
)

/** Hausaufgabe oder Klausur. [dueDate] als epochDay. */
@Entity
data class Entry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long?,
    val title: String,
    val dueDate: Long,
    val isExam: Boolean = false,
    val done: Boolean = false,
    val doneAt: Long? = null,
    val remind: Boolean = true,
)

/** Einmalige Änderung einer Stunde an einem Datum: Ausfall oder anderes Fach. */
@Entity
data class LessonChange(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long,
    val period: Int,
    val cancelled: Boolean,
    val newSubjectId: Long? = null,
)

/** Schnell-Link auf der Übersicht. */
@Entity
data class QuickLink(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val url: String,
    val sort: Int = 0,
)
