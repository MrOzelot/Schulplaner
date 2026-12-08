package de.mrozelot.schulplaner.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import de.mrozelot.schulplaner.AppViewModel
import de.mrozelot.schulplaner.domain.Dates
import de.mrozelot.schulplaner.gemini.GeminiClient
import de.mrozelot.schulplaner.gemini.GeminiException
import de.mrozelot.schulplaner.gemini.RecLesson
import de.mrozelot.schulplaner.gemini.RecognizedTimetable
import de.mrozelot.schulplaner.ui.theme.Ink
import de.mrozelot.schulplaner.ui.theme.Muted
import de.mrozelot.schulplaner.ui.theme.Surface1
import de.mrozelot.schulplaner.ui.theme.Surface2
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun PhotoScreen(vm: AppViewModel, onBack: () -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var key by remember { mutableStateOf(vm.geminiKey) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<RecognizedTimetable?>(null) }
    var editCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val photoUri = remember { photoFileUri(context) }

    fun process(uri: Uri) {
        if (key.isBlank()) {
            error = "Bitte zuerst den API-Schlüssel eintragen."
            return
        }
        vm.updateGeminiKey(key)
        busy = true
        error = null
        scope.launch {
            try {
                val bmp = withContext(Dispatchers.IO) { loadScaled(context, uri) } ?: throw GeminiException("Das Bild konnte nicht geöffnet werden.")
                result = GeminiClient.recognize(bmp, key)
            } catch (e: GeminiException) {
                error = e.message
            } catch (e: Exception) {
                error = "Die Erkennung ist fehlgeschlagen."
            } finally {
                busy = false
            }
        }
    }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) process(photoUri) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> if (uri != null) process(uri) }

    Column(Modifier.fillMaxSize().imePadding()) {
        BackBar(onBack = onBack)
        val rec = result
        if (rec == null) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Stundenplan fotografieren", fontSize = 28.sp, fontWeight = FontWeight.Bold)
                Text("Mach ein Foto vom Stundenplan oder wähle einen Screenshot, z. B. aus dem Schulmanager.", fontSize = 15.sp, color = Muted)
                if (vm.geminiKey.isBlank() || key != vm.geminiKey) {
                    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Surface1).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Gemini-API-Schlüssel", fontWeight = FontWeight.SemiBold)
                        Text("Einmalig kostenlos bei Google AI Studio holen und hier einfügen. Er bleibt nur auf deinem Handy.", fontSize = 13.sp, color = Muted)
                        OutlinedTextField(key, { key = it }, singleLine = true, placeholder = { Text("AIza…") }, modifier = Modifier.fillMaxWidth())
                        TextButton(onClick = { openUrl(context, "https://aistudio.google.com/apikey") }) { Text("Schlüssel holen ↗", color = Ink) }
                    }
                }
                if (busy) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = Ink, modifier = Modifier.width(24.dp).height(24.dp), strokeWidth = 3.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("Stundenplan wird erkannt …", color = Muted)
                    }
                }
                error?.let { Text(it, color = Ink, fontWeight = FontWeight.SemiBold) }
            }
            Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BigButton("Foto aufnehmen", enabled = !busy, onClick = {
                    if (key.isBlank()) error = "Bitte zuerst den API-Schlüssel eintragen." else camera.launch(photoUri)
                })
                SecondaryButton("Bild auswählen", onClick = {
                    if (!busy) picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }, modifier = Modifier.fillMaxWidth())
            }
        } else {
            ReviewGrid(rec, onEdit = { editCell = it }, modifier = Modifier.weight(1f))
            Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp, top = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BigButton("Übernehmen", onClick = { vm.importTimetable(rec); onDone() })
                TextButton(onClick = { result = null }, modifier = Modifier.fillMaxWidth()) { Text("Neues Foto", color = Muted) }
            }
        }
    }

    val current = result
    editCell?.let { (day, period) ->
        if (current == null) return@let
        val l = current.lessons.firstOrNull { it.day == day && it.period == period }
        var subject by remember(day, period) { mutableStateOf(l?.subject ?: "") }
        var room by remember(day, period) { mutableStateOf(l?.room ?: "") }
        var teacher by remember(day, period) { mutableStateOf(l?.teacher ?: "") }
        AlertDialog(
            onDismissRequest = { editCell = null },
            containerColor = Color.White,
            title = { Text("${Dates.weekdayLong[day - 1]}, $period. Stunde") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(subject, { subject = it }, label = { Text("Fach (leer = frei)") }, singleLine = true)
                    OutlinedTextField(room, { room = it }, label = { Text("Raum") }, singleLine = true)
                    OutlinedTextField(teacher, { teacher = it }, label = { Text("Lehrerkürzel") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val others = current.lessons.filterNot { it.day == day && it.period == period }
                    val updated = if (subject.isBlank()) others else others + RecLesson(day, period, subject.trim(), room.trim(), teacher.trim(), false)
                    result = current.copy(lessons = updated)
                    editCell = null
                }) { Text("OK", color = Ink, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { editCell = null }) { Text("Abbrechen", color = Muted) } },
        )
    }
}

@Composable
private fun ReviewGrid(rec: RecognizedTimetable, onEdit: (Pair<Int, Int>) -> Unit, modifier: Modifier) {
    val maxPeriod = maxOf(rec.lessons.maxOfOrNull { it.period } ?: 0, rec.periods.maxOfOrNull { it.period } ?: 0)
    Column(modifier.verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
        Text("Erkannt – bitte prüfen", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text("Fächer, Räume und Lehrerkürzel erkannt. Tippe ein Feld an, um es zu ändern. Felder mit ? waren unsicher.", fontSize = 15.sp, color = Muted, modifier = Modifier.padding(top = 6.dp, bottom = 16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Spacer(Modifier.width(24.dp))
            Dates.weekdayShort.take(5).forEach { Text(it, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Muted, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center) }
        }
        Spacer(Modifier.height(5.dp))
        for (p in 1..maxPeriod) {
            Row(Modifier.padding(bottom = 5.dp), horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("$p", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Muted, modifier = Modifier.width(24.dp))
                for (d in 1..5) {
                    val l = rec.lessons.firstOrNull { it.day == d && it.period == p }
                    val shape = RoundedCornerShape(10.dp)
                    Box(
                        Modifier.weight(1f).height(52.dp).clip(shape)
                            .then(if (l?.uncertain == true) Modifier.dashedBorder(Ink, 10.dp) else Modifier.background(if (l == null) Color.Transparent else Surface2))
                            .clickable { onEdit(d to p) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (l != null) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text((if (l.uncertain) "? " else "") + shortName(l.subject), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                val sub = listOf(l.room, l.teacher).filter { it.isNotBlank() }.joinToString(" · ")
                                if (sub.isNotBlank()) Text(sub, fontSize = 9.sp, color = Muted, maxLines = 1)
                            }
                        } else {
                            Text("+", color = Muted.copy(alpha = 0.4f))
                        }
                    }
                }
            }
        }
        val times = rec.periods.sortedBy { it.period }
        Text(
            if (times.isEmpty()) "Keine Uhrzeiten erkannt – du kannst sie danach unter „Stundenplan bearbeiten“ eintragen."
            else "Stundenzeiten: " + times.joinToString(", ") { "${it.period}. ${Dates.time(it.startMin)}" },
            fontSize = 13.sp, color = Muted, modifier = Modifier.padding(top = 12.dp, bottom = 12.dp),
        )
    }
}

private fun photoFileUri(context: Context): Uri {
    val dir = File(context.cacheDir, "photos").apply { mkdirs() }
    val file = File(dir, "stundenplan.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
}

private fun loadScaled(context: Context, uri: Uri, maxSide: Int = 1600): Bitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
    val scale = maxSide.toFloat() / maxOf(bmp.width, bmp.height)
    return if (scale < 1f) Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true) else bmp
}
