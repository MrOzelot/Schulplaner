package de.mrozelot.schulplaner.gemini

import android.graphics.Bitmap
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class RecPeriod(val period: Int, val startMin: Int, val endMin: Int)

data class RecLesson(
    val day: Int,
    val period: Int,
    val subject: String,
    val room: String = "",
    val teacher: String = "",
    val uncertain: Boolean = false,
)

data class RecognizedTimetable(val periods: List<RecPeriod>, val lessons: List<RecLesson>)

class GeminiException(message: String) : Exception(message)

/** Liest einen Stundenplan aus einem Foto über die Gemini-API. */
object GeminiClient {
    private const val MODEL = "gemini-2.5-flash"

    private val PROMPT = """
        Das Bild zeigt einen Schul-Stundenplan (Montag bis Freitag). Lies ihn vollständig aus.
        Antworte NUR mit JSON in genau dieser Form:
        {"periods":[{"period":1,"start":"08:00","end":"08:45"}],
         "lessons":[{"day":1,"period":1,"subject":"Mathe","room":"211","teacher":"MÜL","uncertain":false}]}
        Regeln:
        - day: 1=Montag, 2=Dienstag, 3=Mittwoch, 4=Donnerstag, 5=Freitag.
        - period: Nummer der Stunde (1, 2, 3 …). Doppelstunden als zwei Einträge.
        - subject: ausgeschriebener Fachname auf Deutsch (z. B. "Mathe", "Deutsch", "Englisch", "Biologie"), Abkürzungen auflösen.
        - room und teacher (Lehrerkürzel) nur, wenn sie im Bild stehen, sonst "".
        - uncertain: true, wenn du ein Feld nicht sicher lesen konntest.
        - periods nur, wenn Uhrzeiten im Bild stehen, sonst [].
        - Freie Stunden weglassen.
    """.trimIndent()

    suspend fun recognize(bitmap: Bitmap, apiKey: String): RecognizedTimetable = withContext(Dispatchers.IO) {
        if (apiKey.isBlank()) throw GeminiException("Bitte zuerst den API-Schlüssel eintragen.")
        val jpeg = ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            out.toByteArray()
        }
        val body = JSONObject()
            .put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray()
                            .put(JSONObject().put("text", PROMPT))
                            .put(
                                JSONObject().put(
                                    "inline_data",
                                    JSONObject()
                                        .put("mime_type", "image/jpeg")
                                        .put("data", Base64.encodeToString(jpeg, Base64.NO_WRAP)),
                                ),
                            ),
                    ),
                ),
            )
            .put("generationConfig", JSONObject().put("response_mime_type", "application/json"))

        val url = URL("https://generativelanguage.googleapis.com/v1beta/models/$MODEL:generateContent")
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20_000
            readTimeout = 90_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("x-goog-api-key", apiKey.trim())
        }
        val text = try {
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val response = stream?.bufferedReader()?.use { it.readText() } ?: ""
            when {
                code == 400 || code == 403 -> throw GeminiException("Der API-Schlüssel wurde abgelehnt. Bitte prüfen.")
                code == 429 -> throw GeminiException("Zu viele Anfragen. Bitte in einer Minute nochmal versuchen.")
                code !in 200..299 -> throw GeminiException("Die Erkennung ist fehlgeschlagen (Fehler $code).")
            }
            JSONObject(response).getJSONArray("candidates").getJSONObject(0)
                .getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text")
        } catch (e: GeminiException) {
            throw e
        } catch (e: java.io.IOException) {
            throw GeminiException("Keine Verbindung. Bitte Internet prüfen.")
        } catch (e: Exception) {
            throw GeminiException("Die Antwort konnte nicht gelesen werden.")
        } finally {
            conn.disconnect()
        }
        parse(text)
    }

    fun parse(text: String): RecognizedTimetable {
        try {
            val cleaned = text.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val root = JSONObject(cleaned)
            val periods = root.optJSONArray("periods")?.let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.getJSONObject(i)
                    val s = parseTime(o.optString("start"))
                    val e = parseTime(o.optString("end"))
                    if (s != null && e != null && e > s) RecPeriod(o.optInt("period"), s, e) else null
                }
            } ?: emptyList()
            val lessons = root.optJSONArray("lessons")?.let { arr ->
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.getJSONObject(i)
                    val day = o.optInt("day")
                    val period = o.optInt("period")
                    if (day !in 1..5 || period < 1) return@mapNotNull null
                    RecLesson(
                        day = day,
                        period = period,
                        subject = o.optString("subject").trim(),
                        room = o.optString("room").trim(),
                        teacher = o.optString("teacher").trim(),
                        uncertain = o.optBoolean("uncertain", false),
                    )
                }
            } ?: emptyList()
            if (lessons.isEmpty()) throw GeminiException("Im Bild wurde kein Stundenplan erkannt.")
            return RecognizedTimetable(periods, lessons)
        } catch (e: GeminiException) {
            throw e
        } catch (e: Exception) {
            throw GeminiException("Die Antwort konnte nicht gelesen werden.")
        }
    }

    private fun parseTime(s: String): Int? {
        val m = Regex("""(\d{1,2})[:.](\d{2})""").find(s) ?: return null
        val h = m.groupValues[1].toInt()
        val min = m.groupValues[2].toInt()
        return if (h in 0..23 && min in 0..59) h * 60 + min else null
    }
}
