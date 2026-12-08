@file:OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)

package de.mrozelot.schulplaner.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.mrozelot.schulplaner.AppViewModel
import de.mrozelot.schulplaner.data.Entry
import de.mrozelot.schulplaner.data.QuickLink
import de.mrozelot.schulplaner.data.Subject
import de.mrozelot.schulplaner.domain.Dates
import de.mrozelot.schulplaner.ui.theme.Border
import de.mrozelot.schulplaner.ui.theme.Ink
import de.mrozelot.schulplaner.ui.theme.Line
import de.mrozelot.schulplaner.ui.theme.Muted
import de.mrozelot.schulplaner.ui.theme.OnDarkMuted
import de.mrozelot.schulplaner.ui.theme.subjectColor
import java.time.LocalDate
import java.time.LocalDateTime

@Composable
fun OverviewScreen(
    vm: AppViewModel,
    now: LocalDateTime,
    onOpenEntry: (Long) -> Unit,
    onNewEntry: () -> Unit,
    onOpenSubjects: () -> Unit,
) {
    val entries by vm.entries.collectAsState()
    val subjects by vm.subjects.collectAsState()
    val links by vm.links.collectAsState()
    val byId = subjects.associateBy { it.id }
    val today = now.toLocalDate()
    val todayDay = today.toEpochDay()
    var showDone by remember { mutableStateOf(false) }
    var editLink by remember { mutableStateOf<QuickLink?>(null) }
    var linkSheet by remember { mutableStateOf(false) }

    val homework = entries.filter { !it.isExam }
    val dueNow = homework.filter { !it.done && it.dueDate <= todayDay }
    val later = homework.filter { !it.done && it.dueDate > todayDay }
    val doneRecent = homework.filter { it.done && it.dueDate >= todayDay - 7 }
    val upcomingExams = entries.filter { it.isExam && it.dueDate >= todayDay }
    val nextExamDay = upcomingExams.minOfOrNull { it.dueDate }
    val nextExams = upcomingExams.filter { it.dueDate == nextExamDay }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(bottom = 110.dp)) {
            item {
                ScreenTitle("Übersicht", "${Dates.long(today)} · KW ${Dates.isoWeek(today)}") {
                    IconButton(onClick = onOpenSubjects) { Icon(Icons.Default.Settings, contentDescription = "Fächer und Farben") }
                }
            }
            item {
                LinkRow(links, onAdd = { editLink = null; linkSheet = true }, onEdit = { editLink = it; linkSheet = true })
            }
            if (nextExams.isNotEmpty()) {
                item {
                    Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp)) {
                        SectionLabel(if (nextExams.size > 1) "Nächste Klausuren" else "Nächste Klausur")
                        SmallSpacer(12.dp)
                        NextExamCard(nextExams, byId, today, onOpenEntry)
                    }
                }
            }
            item {
                Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp)) {
                    SectionLabel("Heute fällig")
                    SmallSpacer(4.dp)
                    if (dueNow.isEmpty()) {
                        Text("Nichts mehr für heute.", color = Muted, fontSize = 15.sp, modifier = Modifier.padding(vertical = 12.dp))
                    }
                }
            }
            items(dueNow, key = { "now${it.id}" }) { e ->
                EntryRow(e, byId[e.subjectId], large = true, today = today, onToggle = { vm.setDone(e, it) }, onClick = { onOpenEntry(e.id) })
            }
            item {
                Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp)) {
                    SectionLabel("Demnächst")
                    SmallSpacer(4.dp)
                    if (later.isEmpty()) {
                        Text("Keine weiteren Hausaufgaben.", color = Muted, fontSize = 15.sp, modifier = Modifier.padding(vertical = 12.dp))
                    }
                }
            }
            items(later, key = { "later${it.id}" }) { e ->
                EntryRow(e, byId[e.subjectId], large = false, today = today, onToggle = { vm.setDone(e, it) }, onClick = { onOpenEntry(e.id) })
            }
            if (doneRecent.isNotEmpty()) {
                item {
                    TextButton(onClick = { showDone = !showDone }, modifier = Modifier.padding(start = 12.dp, top = 8.dp)) {
                        Text(if (showDone) "Erledigte ausblenden" else "${doneRecent.size} erledigt anzeigen", color = Muted)
                    }
                }
                if (showDone) {
                    items(doneRecent, key = { "done${it.id}" }) { e ->
                        EntryRow(e, byId[e.subjectId], large = false, today = today, onToggle = { vm.setDone(e, it) }, onClick = { onOpenEntry(e.id) })
                    }
                }
            }
        }
        FloatingActionButton(
            onClick = onNewEntry,
            containerColor = Ink,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp).size(60.dp),
        ) { Icon(Icons.Default.Add, contentDescription = "Neuer Eintrag") }
    }

    if (linkSheet) {
        LinkSheet(
            link = editLink,
            onDismiss = { linkSheet = false },
            onSave = { vm.saveLink(it); linkSheet = false },
            onDelete = { vm.deleteLink(it); linkSheet = false },
        )
    }
}

@Composable
private fun LinkRow(links: List<QuickLink>, onAdd: () -> Unit, onEdit: (QuickLink) -> Unit) {
    val context = LocalContext.current
    LazyRow(
        contentPadding = PaddingValues(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 8.dp),
    ) {
        items(links, key = { it.id }) { link ->
            Box(
                Modifier.height(40.dp).clip(RoundedCornerShape(50)).border(1.5.dp, Border, RoundedCornerShape(50))
                    .combinedClickable(onClick = { openUrl(context, link.url) }, onLongClick = { onEdit(link) })
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text("${link.name}  ↗", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        item {
            Box(
                Modifier.size(40.dp).clip(CircleShape).dashedBorder(Muted, 20.dp).clickable(onClick = onAdd),
                contentAlignment = Alignment.Center,
            ) { Text("+", fontSize = 20.sp, color = Muted) }
        }
    }
}

fun openUrl(context: android.content.Context, url: String) {
    val fixed = if (url.contains("://")) url.trim() else "https://${url.trim()}"
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fixed)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: Exception) {
    }
}

@Composable
private fun NextExamCard(exams: List<Entry>, byId: Map<Long, Subject>, today: LocalDate, onOpen: (Long) -> Unit) {
    val date = LocalDate.ofEpochDay(exams.first().dueDate)
    val days = date.toEpochDay() - today.toEpochDay()
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Ink).clickable { onOpen(exams.first().id) }.padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                exams.joinToString(" & ") { byId[it.subjectId]?.name ?: it.title.ifBlank { "Klausur" } },
                color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
            )
            val sub = if (exams.size > 1) "${Dates.short(date)} · ${exams.size} Klausuren" else listOf(exams.first().title, Dates.short(date)).filter { it.isNotBlank() }.joinToString(" · ")
            Text(sub, color = OnDarkMuted, fontSize = 14.sp)
        }
        Column(
            Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White).padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (days == 0L) {
                Text("Heute", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Ink)
            } else {
                Text("$days", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text(if (days == 1L) "Tag" else "Tage", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            }
        }
    }
}

@Composable
fun EntryRow(e: Entry, subject: Subject?, large: Boolean, today: LocalDate, onToggle: (Boolean) -> Unit, onClick: () -> Unit) {
    val color = subjectColor(subject?.color)
    val due = LocalDate.ofEpochDay(e.dueDate)
    Column(Modifier.padding(horizontal = 24.dp)) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = if (large) 10.dp else 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(
                checked = e.done,
                onCheckedChange = onToggle,
                colors = CheckboxDefaults.colors(checkedColor = color.dark, uncheckedColor = Border, checkmarkColor = Color.White),
            )
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    e.title.ifBlank { "Hausaufgabe" },
                    fontSize = if (large) 17.sp else 15.sp,
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (e.done) TextDecoration.LineThrough else null,
                    color = if (e.done) Muted else Ink,
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SubjectDot(subject)
                    if (subject?.color != null) Spacer(Modifier.width(6.dp))
                    Text(subject?.name ?: "Ohne Fach", fontSize = 13.sp, color = Muted)
                    if (due.isBefore(today) && !e.done) Text("  · überfällig seit ${Dates.weekdayShort(due)}", fontSize = 13.sp, color = Muted)
                }
            }
            if (!large) Text(if (due == today.plusDays(1)) "morgen" else Dates.weekdayShort(due), fontSize = 13.sp, color = Muted, fontWeight = FontWeight.Medium)
        }
        HorizontalDivider(color = Line)
    }
}

@Composable
private fun LinkSheet(link: QuickLink?, onDismiss: () -> Unit, onSave: (QuickLink) -> Unit, onDelete: (QuickLink) -> Unit) {
    var name by remember { mutableStateOf(link?.name ?: "") }
    var url by remember { mutableStateOf(link?.url ?: "") }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color.White) {
        Column(Modifier.padding(start = 24.dp, end = 24.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(if (link == null) "Link hinzufügen" else "Link bearbeiten", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                url, { url = it }, label = { Text("Adresse") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
            Text(
                "Auf der Übersicht steht nur der Name. Antippen öffnet die Seite direkt – oder die passende App, falls sie installiert ist.",
                fontSize = 13.sp, color = Muted,
            )
            BigButton("Speichern", enabled = name.isNotBlank() && url.isNotBlank(), onClick = {
                onSave((link ?: QuickLink(name = "", url = "")).copy(name = name.trim(), url = url.trim()))
            })
            if (link != null) {
                TextButton(onClick = { onDelete(link) }, modifier = Modifier.fillMaxWidth()) { Text("Link löschen", color = Muted) }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
