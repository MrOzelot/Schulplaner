# Schulplaner v1 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Eine installierbare Android-App (APK) mit Hausaufgaben, Klausuren, Erinnerungen und Stundenplan nach dem Bauplan.

**Architecture:** Ein Modul `app`, Paket `de.mrozelot.schulplaner`. Room-Datenbank als einzige Datenquelle, reine Kotlin-Logik in `domain/` (unit-getestet), Compose-Oberfläche in `ui/`, Erinnerungen über `AlarmManager` + BroadcastReceiver. GitHub Actions baut und signiert die APK und legt sie als Release ab.

**Tech Stack:** Kotlin 2.1, Jetpack Compose (Material 3), Room 2.6 + KSP, AlarmManager, Gemini REST-API (HttpURLConnection + org.json), JUnit 4.

**Spec:** Bauplan „Schulplaner-App – Bauplan“ (Claude Doc) und Design-Entwurf „Schulplaner – App-Design“ (Claude Design).

## Global Constraints

- minSdk 26 (Android 8), targetSdk/compileSdk 35.
- Look: Schwarz-Weiß, Schrift-Farbe #111111, Sekundär #6B6B6B, Linien #ECECEC, Flächen #F2F2F2; große Tippflächen (≥ 44 dp).
- Daten nur auf dem Gerät; Gemini-Schlüssel nur in SharedPreferences.
- Standard-Erinnerungen: Hausaufgaben am Vortag 16:00; Klausuren 1 Woche (aus), 3 Tage (an), 1 Tag (an) um 17:00; Tagesübersicht 7:00 (aus).
- Keine A/B-Wochen; Schultage Mo–Fr.
- Fach-Erkennung: laufende Stunde → dieses Fach; Pause danach bzw. bis 10 Min. nach Stundenende → gerade beendetes Fach; sonst keins.
- Änderungen/Ausfälle gelten nur für ein Datum.
- Alle Texte auf Deutsch.

## Review Focus

- Keine Stundenzeiten eingetragen → Fach-Erkennung und „Nächste Stunde“ liefern `null`, App stürzt nicht ab.
- Fach hat keine weitere Stunde (z. B. gelöscht) → Fälligkeits-Vorschlag fällt auf „Morgen“ zurück.
- Erinnerungszeit liegt in der Vergangenheit (Eintrag für morgen um 18 Uhr angelegt) → keine Erinnerung planen, nicht sofort feuern.
- Ausfall an einem Tag, an dem das Fach zweimal liegt → Aufgabe wandert genau einmal zur nächsten nicht ausgefallenen Stunde.
- Gemini liefert kaputtes JSON / kein Netz → verständliche Fehlermeldung, manuelles Eintragen bleibt möglich.

---

## File Structure

```
app/src/main/java/de/mrozelot/schulplaner/
  data/Entities.kt        Subject, Lesson, PeriodTime, Task, LessonChange, QuickLink
  data/Daos.kt            DAOs (Flow-basiert)
  data/AppDatabase.kt     Room-DB + Singleton
  data/Settings.kt        SharedPreferences-Wrapper (Erinnerungen, Gemini-Key, Onboarding)
  domain/Schedule.kt      Fach-Erkennung, nächste Stunde, Ausfall-Verschiebung
  domain/Reminders.kt     Berechnung der Erinnerungszeitpunkte
  domain/Dates.kt         KW, deutsche Datumsformate
  reminders/*.kt          AlarmScheduler, ReminderReceiver, DoneReceiver, BootReceiver, Notifications
  gemini/GeminiClient.kt  Foto → Stundenplan
  ui/theme/*.kt           Farben, Typo, Fachfarben-Palette
  ui/*.kt                 Screens (Overview, TaskEdit, Exams, Timetable, Reminders, Subjects, SubjectDetail, Links, Onboarding, TimetableEdit)
  MainActivity.kt, App.kt, AppViewModel.kt
app/src/test/java/de/mrozelot/schulplaner/domain/*Test.kt
.github/workflows/build.yml
```

### Task 1: Gerüst + CI
- [ ] Gradle (ohne Wrapper; CI nutzt setup-gradle 8.11.1), Manifest, leere MainActivity, Workflow, der `gradle testDebugUnitTest assembleRelease` ausführt und die signierte APK als Release `v1.0.<run>` hochlädt. Signatur aus Repo-Secrets `KEYSTORE_B64`, `KEYSTORE_PASSWORD`.
- [ ] Push, Workflow grün.

### Task 2: Domain-Logik (TDD)
- `detectSubject(now: LocalDateTime, lessons: List<Lesson>, times: List<PeriodTime>): Long?`
- `nextLessonDate(subjectId: Long, from: LocalDateTime, lessons, times, changes: List<LessonChange>): LocalDate?`
- `shiftForCancellation(tasks: List<Task>, cancelled: LessonChange, lessons, times, changes): List<Task>`
- `reminderTimes(task: Task, s: ReminderSettings, now: LocalDateTime): List<LocalDateTime>`
- `isoWeek(date: LocalDate): Int`
- [ ] Tests zuerst (inkl. Review Focus), dann Implementierung, CI grün.

### Task 3: Datenbank + Settings
- [ ] Entities/DAOs/DB, Settings. Kompiliert in CI.

### Task 4: Erinnerungen
- [ ] Planen/Abbrechen pro Aufgabe, Benachrichtigung mit „Erledigt“/„Öffnen“, Neustart-Empfänger, Tagesübersicht.

### Task 5: Oberfläche
- [ ] Übersicht (Links, nächste Klausuren, Heute/Demnächst), Neu/Bearbeiten (Auto-Fach, „Nächste Std.“), Klausuren (nächster Tag groß), Stundenplan Tag/Woche (Größe nach Nähe, Ausfall per Long-Press, Ändern per Drag & Drop + Abfrage), Erinnerungen, Fächer & Farben, Fach bearbeiten, Link hinzufügen, Onboarding (Fächer, Stundenplan von Hand, Foto).

### Task 6: Foto-Erkennung
- [ ] GeminiClient + Prüfen-Raster; Fehlerfälle aus Review Focus.

### Task 7: Release
- [ ] CI grün, Release mit APK vorhanden.
