@file:OptIn(ExperimentalLayoutApi::class)

package de.mrozelot.schulplaner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import de.mrozelot.schulplaner.AppViewModel
import de.mrozelot.schulplaner.data.Entry
import de.mrozelot.schulplaner.domain.Dates
import de.mrozelot.schulplaner.domain.Schedule
import de.mrozelot.schulplaner.ui.theme.Ink
import de.mrozelot.schulplaner.ui.theme.Muted
import de.mrozelot.schulplaner.ui.theme.Surface1
import de.mrozelot.schulplaner.ui.theme.Surface2
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

@Composable
fun EntryEditScreen(vm: AppViewModel, entryId: Long?, startAsExam: Boolean, now: LocalDateTime, onClose: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val subjects by vm.subjects.collectAsState()
    val lessons by vm.lessons.collectAsState()
    val times by vm.times.collectAsState()
    val changes by vm.changes.collectAsState()
    val existing = remember(entryId) { entryId?.let { id -> vm.entries.value.firstOrNull { it.id == id } } }
    val today = now.toLocalDate()

    val detectedPeriod = remember { if (existing == null) Schedule.detectPeriod(now, times) else null }
    val detectedSubject = remember { if (existing == null) Schedule.detectSubject(now, lessons, times, changes) else null }

    var isExam by remember { mutableStateOf(existing?.isExam ?: startAsExam) }
    var subjectId by remember { mutableStateOf(existing?.subjectId ?: detectedSubject) }
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var remind by remember { mutableStateOf(existing?.remind ?: true) }
    // null = automatisch (nächste Stunde des Fachs, sonst morgen)
    var pickedDue by remember { mutableStateOf(existing?.let { LocalDate.ofEpochDay(it.dueDate) }) }
    val nextDate = subjectId?.let { Schedule.nextLessonDate(it, now, lessons, times, changes) }
    val due = pickedDue ?: (nextDate ?: today.plusDays(1))
    var addSubject by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().imePadding()) {
        BackBar(title = if (existing == null) "Neu" else "Bearbeiten", onBack = onClose) {
            if (existing != null) TextButton(onClick = { confirmDelete = true }) { Text("Löschen", color = Muted) }
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp),
        ) {
            Segmented(listOf("Hausaufgabe", "Klausur"), if (isExam) 1 else 0, { isExam = it == 1 }, Modifier.padding(top = 8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SectionLabel("Fach", Modifier.weight(1f))
                    if (detectedPeriod != null && subjectId != null && subjectId == detectedSubject) {
                        Text(
                            "Automatisch: $detectedPeriod. Stunde",
                            fontSize = 12.sp, fontWeight = FontWeight.Medium,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Surface2).padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    subjects.forEach { s ->
                        Pill(s.name, selected = s.id == subjectId, onClick = { subjectId = if (subjectId == s.id) null else s.id })
                    }
                    Pill("+ Fach", selected = false, onClick = { addSubject = true })
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel(if (isExam) "Thema" else "Aufgabe")
                OutlinedTextField(
                    title, { title = it },
                    placeholder = { Text(if (isExam) "z. B. Genetik" else "z. B. S. 42, Nr. 3–5") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionLabel(if (isExam) "Datum" else "Fällig am")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (nextDate != null) {
                        Pill(
                            "Nächste Std. ${Dates.weekdayShort(nextDate)}",
                            selected = due == nextDate,
                            onClick = { pickedDue = nextDate },
                            modifier = Modifier.weight(1f),
                            height = 52.dp,
                        )
                    }
                    Pill("Morgen", selected = due == today.plusDays(1) && due != nextDate, onClick = { pickedDue = today.plusDays(1) }, modifier = Modifier.weight(1f), height = 52.dp)
                    val custom = due != nextDate && due != today.plusDays(1)
                    Pill(
                        if (custom) Dates.short(due) else "Datum …",
                        selected = custom,
                        onClick = { pickDate(context, due) { pickedDue = it } },
                        modifier = Modifier.weight(1f),
                        height = 52.dp,
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Surface1).clickable { remind = !remind }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Erinnerung", fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    val s = vm.reminderSettings
                    val desc = if (isExam) {
                        listOfNotNull(
                            if (s.examWeek) "1 Woche" else null,
                            if (s.exam3Days) "3 Tage" else null,
                            if (s.exam1Day) "1 Tag" else null,
                        ).joinToString(", ").ifBlank { "keine" } + " vorher, ${Dates.time(s.examMinutes)}"
                    } else {
                        "${Dates.short(due.minusDays(1))}, ${Dates.time(s.homeworkMinutes)} (am Vortag)"
                    }
                    Text(desc, fontSize = 13.sp, color = Muted)
                }
                Switch(remind, { remind = it }, colors = SwitchDefaults.colors(checkedTrackColor = Ink, checkedThumbColor = Color.White))
            }
        }
        BigButton(
            "Speichern",
            enabled = title.isNotBlank() || subjectId != null,
            onClick = {
                vm.saveEntry(
                    (existing ?: Entry(subjectId = null, title = "", dueDate = 0)).copy(
                        subjectId = subjectId,
                        title = title.trim(),
                        dueDate = due.toEpochDay(),
                        isExam = isExam,
                        remind = remind,
                    ),
                )
                onClose()
            },
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 24.dp),
        )
    }

    if (addSubject) {
        TextInputDialog(
            title = "Neues Fach",
            label = "Name",
            initial = "",
            onDismiss = { addSubject = false },
            onConfirm = { name ->
                addSubject = false
                if (name.isNotBlank()) scope.launch { subjectId = vm.addSubject(name) }
            },
        )
    }
    if (confirmDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Eintrag löschen?") },
            confirmButton = { TextButton(onClick = { vm.deleteEntry(existing); confirmDelete = false; onClose() }) { Text("Löschen", color = Ink) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Abbrechen", color = Muted) } },
            containerColor = Color.White,
        )
    }
}

@Composable
fun TextInputDialog(title: String, label: String, initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(text, { text = it }, label = { Text(label) }, singleLine = true) },
        confirmButton = { TextButton(onClick = { onConfirm(text.trim()) }) { Text("OK", color = Ink) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen", color = Muted) } },
        containerColor = Color.White,
    )
}
