package de.mrozelot.schulplaner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.mrozelot.schulplaner.AppViewModel
import de.mrozelot.schulplaner.data.Entry
import de.mrozelot.schulplaner.data.Lesson
import de.mrozelot.schulplaner.data.LessonChange
import de.mrozelot.schulplaner.data.PeriodTime
import de.mrozelot.schulplaner.domain.Dates
import de.mrozelot.schulplaner.domain.Schedule
import de.mrozelot.schulplaner.ui.theme.Ink
import de.mrozelot.schulplaner.ui.theme.Line
import de.mrozelot.schulplaner.ui.theme.Muted
import de.mrozelot.schulplaner.ui.theme.OnDarkMuted
import java.time.LocalDate

@Composable
fun ExamsScreen(vm: AppViewModel, today: LocalDate, onOpen: (Long) -> Unit, onNew: () -> Unit) {
    val entries by vm.entries.collectAsState()
    val subjects by vm.subjects.collectAsState()
    val lessons by vm.lessons.collectAsState()
    val times by vm.times.collectAsState()
    val changes by vm.changes.collectAsState()
    val byId = subjects.associateBy { it.id }
    val exams = entries.filter { it.isExam }
    val upcoming = exams.filter { it.dueDate >= today.toEpochDay() }.sortedBy { it.dueDate }
    val past = exams.filter { it.dueDate < today.toEpochDay() }.sortedByDescending { it.dueDate }.take(5)
    val firstDay = upcoming.firstOrNull()?.dueDate
    val first = upcoming.filter { it.dueDate == firstDay }
    val later = upcoming.filter { it.dueDate != firstDay }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(contentPadding = PaddingValues(bottom = 110.dp)) {
            item { ScreenTitle("Klausuren", "${upcoming.size} anstehend") }
            if (upcoming.isEmpty()) {
                item { EmptyHint("Keine Klausuren eingetragen. Tippe auf +.", Modifier.padding(horizontal = 24.dp)) }
            }
            if (first.isNotEmpty()) {
                item {
                    val date = LocalDate.ofEpochDay(firstDay!!)
                    val days = date.toEpochDay() - today.toEpochDay()
                    Column(
                        Modifier.padding(horizontal = 24.dp, vertical = 12.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Ink).padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    if (first.size > 1) "Als Nächstes · ${first.size} Klausuren" else "Als Nächstes",
                                    color = OnDarkMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                                )
                                Text(Dates.short(date), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                            if (days == 0L) {
                                Text("Heute", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                            } else {
                                Text("$days", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(4.dp))
                                Text(if (days == 1L) "Tag" else "Tage", color = OnDarkMuted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
                            }
                        }
                        first.forEach { e ->
                            val period = periodOf(e, lessons, times, changes)
                            Column(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White).clickable { onOpen(e.id) }.padding(16.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    SubjectDot(byId[e.subjectId], 10.dp)
                                    if (byId[e.subjectId]?.color != null) Spacer(Modifier.width(8.dp))
                                    Text(byId[e.subjectId]?.name ?: "Klausur", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Ink)
                                }
                                val sub = listOfNotNull(e.title.ifBlank { null }, period?.let { "$it. Stunde" }).joinToString(" · ")
                                if (sub.isNotBlank()) Text(sub, fontSize = 14.sp, color = Muted)
                            }
                        }
                    }
                }
            }
            if (later.isNotEmpty()) {
                item { SectionLabel("Später", Modifier.padding(start = 24.dp, top = 16.dp, bottom = 4.dp)) }
                items(later, key = { it.id }) { e ->
                    val date = LocalDate.ofEpochDay(e.dueDate)
                    Column(Modifier.padding(horizontal = 24.dp)) {
                        Row(Modifier.fillMaxWidth().clickable { onOpen(e.id) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    SubjectDot(byId[e.subjectId])
                                    if (byId[e.subjectId]?.color != null) Spacer(Modifier.width(6.dp))
                                    Text(byId[e.subjectId]?.name ?: "Klausur", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                                }
                                Text(listOf(e.title, Dates.short(date)).filter { it.isNotBlank() }.joinToString(" · "), fontSize = 13.sp, color = Muted)
                            }
                            Text(Dates.relative(date, today), fontSize = 14.sp, color = Muted, fontWeight = FontWeight.SemiBold)
                        }
                        HorizontalDivider(color = Line)
                    }
                }
            }
            if (past.isNotEmpty()) {
                item { SectionLabel("Vergangen", Modifier.padding(start = 24.dp, top = 20.dp, bottom = 4.dp)) }
                items(past, key = { "p${it.id}" }) { e ->
                    Text(
                        listOf(byId[e.subjectId]?.name ?: "Klausur", e.title, Dates.short(LocalDate.ofEpochDay(e.dueDate))).filter { it.isNotBlank() }.joinToString(" · "),
                        fontSize = 14.sp, color = Muted,
                        modifier = Modifier.fillMaxWidth().clickable { onOpen(e.id) }.padding(horizontal = 24.dp, vertical = 8.dp),
                    )
                }
            }
        }
        FloatingActionButton(
            onClick = onNew,
            containerColor = Ink,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp).size(60.dp),
        ) { Icon(Icons.Default.Add, contentDescription = "Neue Klausur") }
    }
}

/** Erste Stunde des Klausurfachs am Klausurtag, falls im Stundenplan. */
private fun periodOf(e: Entry, lessons: List<Lesson>, times: List<PeriodTime>, changes: List<LessonChange>): Int? {
    val sid = e.subjectId ?: return null
    val date = LocalDate.ofEpochDay(e.dueDate)
    return Schedule.periods(lessons, times).firstOrNull { Schedule.effectiveSubject(date, it, lessons, changes) == sid }
}
