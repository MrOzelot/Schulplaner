package de.mrozelot.schulplaner

import android.app.Application
import de.mrozelot.schulplaner.data.AppDatabase
import de.mrozelot.schulplaner.data.Settings
import de.mrozelot.schulplaner.reminders.Notifications

class App : Application() {
    val db: AppDatabase by lazy { AppDatabase.get(this) }
    val settings: Settings by lazy { Settings(this) }

    override fun onCreate() {
        super.onCreate()
        Notifications.createChannel(this)
    }
}
