package de.mrozelot.schulplaner.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDao {
    @Query("SELECT * FROM Subject ORDER BY name COLLATE NOCASE")
    fun all(): Flow<List<Subject>>

    @Query("SELECT * FROM Subject")
    suspend fun list(): List<Subject>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(subject: Subject): Long

    @Delete
    suspend fun delete(subject: Subject)
}

@Dao
interface LessonDao {
    @Query("SELECT * FROM Lesson")
    fun all(): Flow<List<Lesson>>

    @Query("SELECT * FROM Lesson")
    suspend fun list(): List<Lesson>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(lesson: Lesson): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAll(lessons: List<Lesson>)

    @Query("DELETE FROM Lesson WHERE weekday = :weekday AND period = :period")
    suspend fun deleteAt(weekday: Int, period: Int)

    @Query("DELETE FROM Lesson WHERE subjectId = :subjectId")
    suspend fun deleteForSubject(subjectId: Long)

    @Query("DELETE FROM Lesson")
    suspend fun deleteAll()
}

@Dao
interface PeriodTimeDao {
    @Query("SELECT * FROM PeriodTime ORDER BY period")
    fun all(): Flow<List<PeriodTime>>

    @Query("SELECT * FROM PeriodTime ORDER BY period")
    suspend fun list(): List<PeriodTime>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAll(times: List<PeriodTime>)

    @Query("DELETE FROM PeriodTime")
    suspend fun deleteAll()
}

@Dao
interface EntryDao {
    @Query("SELECT * FROM Entry ORDER BY dueDate, id")
    fun all(): Flow<List<Entry>>

    @Query("SELECT * FROM Entry")
    suspend fun list(): List<Entry>

    @Query("SELECT * FROM Entry WHERE id = :id")
    suspend fun get(id: Long): Entry?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(entry: Entry): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAll(entries: List<Entry>)

    @Delete
    suspend fun delete(entry: Entry)

    @Query("UPDATE Entry SET done = :done, doneAt = :doneAt WHERE id = :id")
    suspend fun setDone(id: Long, done: Boolean, doneAt: Long?)
}

@Dao
interface LessonChangeDao {
    @Query("SELECT * FROM LessonChange ORDER BY id")
    fun all(): Flow<List<LessonChange>>

    @Query("SELECT * FROM LessonChange ORDER BY id")
    suspend fun list(): List<LessonChange>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(change: LessonChange): Long

    @Query("DELETE FROM LessonChange WHERE date = :date AND period = :period")
    suspend fun deleteAt(date: Long, period: Int)
}

@Dao
interface QuickLinkDao {
    @Query("SELECT * FROM QuickLink ORDER BY sort, id")
    fun all(): Flow<List<QuickLink>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(link: QuickLink): Long

    @Delete
    suspend fun delete(link: QuickLink)
}
