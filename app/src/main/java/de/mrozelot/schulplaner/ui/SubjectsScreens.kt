@file:OptIn(ExperimentalLayoutApi::class)

package de.mrozelot.schulplaner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.mrozelot.schulplaner.AppViewModel
import de.mrozelot.schulplaner.data.Lesson
import de.mrozelot.schulplaner.data.Subject
import de.mrozelot.schulplaner.domain.Dates
import de.mrozelot.schulplaner.ui.theme.Ink
import de.mrozelot.schulplaner.ui.theme.Line
import de.mrozelot.schulplaner.ui.theme.Muted
import de.mrozelot.schulplaner.ui.theme.Surface2
import de.mrozelot.schulplaner.ui.theme.SubjectColors
import de.mrozelot.schulplaner.ui.theme.subjectColor

@Composable
fun SubjectsScreen(vm: AppViewModel, onBack: () -> Unit, onOpen: (Long) -> Unit, onEditTimetable: () -> Unit, onPhoto: () -> Unit) {
    val subjects by vm.subjects.collectAsState()
    var add by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        BackBar(onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
            Text("Fächer & Farben", fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("Tippe auf ein Fach, um Farbe, Lehrkraft und Räume zu ändern.", fontSize = 15.sp, color = Muted, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
            subjects.forEach { s ->
                Row(Modifier.fillMaxWidth().clickable { onOpen(s.id) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ColorCircle(s.color, 28)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(s.name, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        val sub = listOf(s.teacherShort, s.defaultRoom).filter { it.isNotBlank() }.joinToString(" · ")
                        if (sub.isNotBlank()) Text(sub, fontSize = 13.sp, color = Muted)
                    }
                    Text(subjectColor(s.color).label, fontSize = 14.sp, color = Muted)
                }
                HorizontalDivider(color = Line)
            }
            TextButton(onClick = { add = true }, modifier = Modifier.padding(top = 4.dp)) { Text("+ Fach hinzufügen", color = Ink) }

            SectionLabel("Stundenplan", Modifier.padding(top = 20.dp, bottom = 4.dp))
            SettingRow("Stundenplan", "Von Hand bearbeiten", onClick = onEditTimetable)
            HorizontalDivider(color = Line)
            SettingRow("Stundenplan", "Neu fotografieren", sub = "Erkennt Fächer, Räume und Lehrerkürzel", onClick = onPhoto)
            Spacer(Modifier.height(32.dp))
        }
    }
    if (add) {
        TextInputDialog("Neues Fach", "Name", "", onDismiss = { add = false }, onConfirm = {
            add = false
            if (it.isNotBlank()) vm.addSubjects(listOf(it))
        })
    }
}

@Composable
fun ColorCircle(key: String?, sizeDp: Int) {
    val c = subjectColor(key)
    if (key == null) {
        Box(Modifier.size(sizeDp.dp).clip(CircleShape).border(2.dp, Ink, CircleShape))
    } else {
        Box(Modifier.size(sizeDp.dp).clip(CircleShape).background(c.solid))
    }
}

@Composable
fun SubjectDetailScreen(vm: AppViewModel, subjectId: Long, onBack: () -> Unit) {
    val subjects by vm.subjects.collectAsState()
    val lessons by vm.lessons.collectAsState()
    val subject = subjects.firstOrNull { it.id == subjectId }
    if (subject == null) {
        Column { BackBar(onBack = onBack) }
        return
    }
    var name by remember(subjectId) { mutableStateOf(subject.name) }
    var teacherShort by remember(subjectId) { mutableStateOf(subject.teacherShort) }
    var teacherName by remember(subjectId) { mutableStateOf(subject.teacherName) }
    var room by remember(subjectId) { mutableStateOf(subject.defaultRoom) }
    var editLesson by remember { mutableStateOf<Lesson?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun save(s: Subject) = vm.saveSubject(s)

    Column(Modifier.fillMaxSize().imePadding()) {
        BackBar(onBack = onBack) {
            TextButton(onClick = { confirmDelete = true }) { Text("Löschen", color = Muted) }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ColorCircle(subject.color, 16)
                Spacer(Modifier.width(12.dp))
                Text(subject.name, fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedTextField(name, { name = it; if (it.isNotBlank()) save(subject.copy(name = it.trim())) }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            SectionLabel("Farbe")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).border(if (subject.color == null) 3.dp else 2.dp, Ink, CircleShape)
                        .clickable { save(subject.copy(color = null)) },
                    contentAlignment = Alignment.Center,
                ) { Text(if (subject.color == null) "✓" else "Std", fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                SubjectColors.forEach { c ->
                    val sel = subject.color == c.key
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(c.solid).clickable { save(subject.copy(color = c.key)) },
                        contentAlignment = Alignment.Center,
                    ) { if (sel) Text("✓", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp) }
                }
            }

            SectionLabel("Lehrkraft & Raum", Modifier.padding(top = 8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(teacherShort, { teacherShort = it; save(subject.copy(teacherShort = it.trim())) }, label = { Text("Kürzel") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(room, { room = it; save(subject.copy(defaultRoom = it.trim())) }, label = { Text("Standardraum") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            OutlinedTextField(teacherName, { teacherName = it; save(subject.copy(teacherName = it.trim())) }, label = { Text("Name der Lehrkraft (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            SectionLabel("Stunden & Räume", Modifier.padding(top = 8.dp))
            val mine = lessons.filter { it.subjectId == subjectId }.sortedWith(compareBy({ it.weekday }, { it.period }))
            if (mine.isEmpty()) Text("Dieses Fach steht noch nicht im Stundenplan.", fontSize = 14.sp, color = Muted)
            Column {
                mine.forEach { l ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(Dates.weekdayLong[l.weekday - 1], fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.width(100.dp))
                        Text("${l.period}. Std.", fontSize = 14.sp, color = Muted, modifier = Modifier.weight(1f))
                        if (l.room != null) {
                            Text("abweichend", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Surface2).padding(horizontal = 6.dp, vertical = 2.dp))
                            Spacer(Modifier.width(8.dp))
                        }
                        Text(
                            l.room ?: subject.defaultRoom.ifBlank { "Raum" },
                            fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Surface2).clickable { editLesson = l }.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                    HorizontalDivider(color = Line)
                }
            }
            Text("Ein Raum pro Stunde überschreibt den Standardraum.", fontSize = 13.sp, color = Muted, modifier = Modifier.padding(bottom = 32.dp))
        }
    }

    editLesson?.let { l ->
        TextInputDialog(
            title = "${Dates.weekdayLong[l.weekday - 1]}, ${l.period}. Stunde",
            label = "Raum (leer = Standardraum)",
            initial = l.room ?: "",
            onDismiss = { editLesson = null },
            onConfirm = { vm.setLessonRoom(l, it); editLesson = null },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = Color.White,
            title = { Text("${subject.name} löschen?") },
            text = { Text("Das Fach wird auch aus dem Stundenplan entfernt. Einträge bleiben erhalten.") },
            confirmButton = { TextButton(onClick = { confirmDelete = false; vm.deleteSubject(subject); onBack() }) { Text("Löschen", color = Ink) } },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Abbrechen", color = Muted) } },
        )
    }
}
