package de.mrozelot.schulplaner.data

import android.content.Context
import de.mrozelot.schulplaner.domain.ReminderSettings

/** Einstellungen, die nur auf dem Gerät gespeichert werden. */
class Settings(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var onboardingDone: Boolean
        get() = prefs.getBoolean("onboardingDone", false)
        set(v) = prefs.edit().putBoolean("onboardingDone", v).apply()

    var geminiKey: String
        get() = prefs.getString("geminiKey", "") ?: ""
        set(v) = prefs.edit().putString("geminiKey", v.trim()).apply()

    var reminders: ReminderSettings
        get() {
            val d = ReminderSettings()
            return ReminderSettings(
                homeworkEnabled = prefs.getBoolean("hwOn", d.homeworkEnabled),
                homeworkMinutes = prefs.getInt("hwMin", d.homeworkMinutes),
                examWeek = prefs.getBoolean("ex7", d.examWeek),
                exam3Days = prefs.getBoolean("ex3", d.exam3Days),
                exam1Day = prefs.getBoolean("ex1", d.exam1Day),
                examMinutes = prefs.getInt("exMin", d.examMinutes),
                morningEnabled = prefs.getBoolean("mOn", d.morningEnabled),
                morningMinutes = prefs.getInt("mMin", d.morningMinutes),
            )
        }
        set(s) {
            prefs.edit()
                .putBoolean("hwOn", s.homeworkEnabled)
                .putInt("hwMin", s.homeworkMinutes)
                .putBoolean("ex7", s.examWeek)
                .putBoolean("ex3", s.exam3Days)
                .putBoolean("ex1", s.exam1Day)
                .putInt("exMin", s.examMinutes)
                .putBoolean("mOn", s.morningEnabled)
                .putInt("mMin", s.morningMinutes)
                .apply()
        }
}
