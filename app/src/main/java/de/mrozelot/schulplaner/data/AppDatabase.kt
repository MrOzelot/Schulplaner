package de.mrozelot.schulplaner.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [Subject::class, Lesson::class, PeriodTime::class, Entry::class, LessonChange::class, QuickLink::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun subjects(): SubjectDao
    abstract fun lessons(): LessonDao
    abstract fun times(): PeriodTimeDao
    abstract fun entries(): EntryDao
    abstract fun changes(): LessonChangeDao
    abstract fun links(): QuickLinkDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "schulplaner.db")
                    .build()
                    .also { instance = it }
            }
    }
}
