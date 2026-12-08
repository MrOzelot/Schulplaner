@file:OptIn(ExperimentalLayoutApi::class)

package de.mrozelot.schulplaner.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.mrozelot.schulplaner.AppViewModel
import de.mrozelot.schulplaner.data.PeriodTime
import de.mrozelot.schulplaner.domain.Dates
import de.mrozelot.schulplaner.domain.Schedule
import de.mrozelot.schulplaner.ui.theme.Ink
import de.mrozelot.schulplaner.ui.theme.Line
import de.mrozelot.schulplaner.ui.theme.Muted

/** Stundenzeiten und regulären Stundenplan von Hand eintragen. */
@Composable
fun TimetableEditScreen(vm: AppViewModel, doneLabel: String, onBack: () -> Unit, onDone: () -> Unit) {
    val context = LocalContext.current
    val subjects by vm.subjects.collectAsState()
    val lessons by vm.lessons.collectAsState()
    val times by vm.times.collectAsState()
    val byId = subjects.associateBy { it.id }
    var day by remember { mutableIntStateOf(1) }
    var editPeriod by remember { mutableStateOf<Int?>(null) }

    val periods = (Schedule.periods(lessons, times).ifEmpty { listOf(1, 2, 3, 4, 5, 6) })

    fun addPeriod() {
        val last = times.maxByOrNull { it.period }
        val next = if (last == null) PeriodTime(1, 8 * 60, 8 * 60 + 45) else PeriodTime(last.period + 1, last.endMin + 5, last.endMin + 50)
        vm.saveTimes(times + next)
    }

    Column(Modifier.fillMaxSize()) {
        BackBar("Stundenplan bearbeiten", onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
            SectionLabel("Stundenzeiten", Modifier.padding(top = 8.dp, bottom = 4.dp))
            if (times.isEmpty()) {
                Text("Noch keine Zeiten. Ohne Zeiten kann die App das Fach nicht automatisch erkennen.", fontSize = 13.sp, color = Muted)
            }
            times.sortedBy { it.period }.forEach { t ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${t.period}. Stunde", fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                    TextButton(onClick = { pickTime(context, t.startMin) { m -> vm.saveTimes(times.map { if (it.period == t.period) it.copy(startMin = m, endMin = maxOf(it.endMin, m + 5)) else it }) } }) {
                        Text(Dates.time(t.startMin), color = Ink, fontWeight = FontWeight.SemiBold)
                    }
                    Text("–", color = Muted)
                    TextButton(onClick = { pickTime(context, t.endMin) { m -> vm.saveTimes(times.map { if (it.period == t.period) it.copy(endMin = maxOf(m, it.startMin + 5)) else it }) } }) {
                        Text(Dates.time(t.endMin), color = Ink, fontWeight = FontWeight.SemiBold)
                    }
                    if (t.period == times.maxOf { it.period }) {
                        TextButton(onClick = { vm.saveTimes(times.filter { it.period != t.period }) }) { Text("✕", color = Muted) }
                    } else {
                        Spacer(Modifier.width(48.dp))
                    }
                }
                HorizontalDivider(color = Line)
            }
            TextButton(onClick = { addPeriod() }) { Text("+ Stunde hinzufügen", color = Ink) }

            SectionLabel("Stunden", Modifier.padding(top = 20.dp, bottom = 8.dp))
            Segmented(Dates.weekdayShort.take(5), day - 1, { day = it + 1 })
            Spacer(Modifier.width(8.dp))
            periods.forEach { p ->
                val lesson = lessons.firstOrNull { it.weekday == day && it.period == p }
                val subject = lesson?.let { byId[it.subjectId] }
                Row(Modifier.fillMaxWidth().clickable { editPeriod = p }.padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("$p", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Muted, modifier = Modifier.width(28.dp))
                    Column(Modifier.weight(1f)) {
                        Text(subject?.name ?: "frei", fontSize = 16.sp, fontWeight = FontWeight.Medium, color = if (subject == null) Muted else Ink)
                        val room = lesson?.room ?: subject?.defaultRoom ?: ""
                        if (room.isNotBlank()) Text(room, fontSize = 13.sp, color = Muted)
                    }
                    Text("›", fontSize = 22.sp, color = Muted)
                }
                HorizontalDivider(color = Line)
            }
            if (times.isEmpty() && lessons.isEmpty()) {
                Text("Tipp: Erst Stundenzeiten eintragen, dann die Fächer pro Tag.", fontSize = 13.sp, color = Muted, modifier = Modifier.padding(top = 8.dp))
            }
        }
        BigButton(doneLabel, onDone, Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 24.dp))
    }

    editPeriod?.let { p ->
        val lesson = lessons.firstOrNull { it.weekday == day && it.period == p }
        var chosen by remember(p, day) { mutableStateOf(lesson?.subjectId) }
        var room by remember(p, day) { mutableStateOf(lesson?.room ?: "") }
        AlertDialog(
            onDismissRequest = { editPeriod = null },
            containerColor = Color.White,
            title = { Text("${Dates.weekdayLong[day - 1]}, $p. Stunde") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pill("frei", selected = chosen == null, onClick = { chosen = null })
                        subjects.forEach { s -> Pill(s.name, selected = chosen == s.id, onClick = { chosen = s.id }) }
                    }
                    if (subjects.isEmpty()) Text("Lege zuerst unter „Fächer & Farben“ Fächer an.", fontSize = 13.sp, color = Muted)
                    OutlinedTextField(
                        room, { room = it },
                        label = { Text("Raum (leer = Standardraum)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.setLesson(day, p, chosen, room); editPeriod = null }) { Text("Speichern", color = Ink, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { editPeriod = null }) { Text("Abbrechen", color = Muted) } },
        )
    }
}
