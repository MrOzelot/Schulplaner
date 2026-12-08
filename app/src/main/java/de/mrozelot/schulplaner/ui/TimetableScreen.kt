@file:OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)

package de.mrozelot.schulplaner.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.mrozelot.schulplaner.AppViewModel
import de.mrozelot.schulplaner.ChangeUndo
import de.mrozelot.schulplaner.data.Lesson
import de.mrozelot.schulplaner.data.LessonChange
import de.mrozelot.schulplaner.data.PeriodTime
import de.mrozelot.schulplaner.data.Subject
import de.mrozelot.schulplaner.domain.Dates
import de.mrozelot.schulplaner.domain.Schedule
import de.mrozelot.schulplaner.ui.theme.Border
import de.mrozelot.schulplaner.ui.theme.Ink
import de.mrozelot.schulplaner.ui.theme.Line
import de.mrozelot.schulplaner.ui.theme.Muted
import de.mrozelot.schulplaner.ui.theme.OnDarkMuted
import de.mrozelot.schulplaner.ui.theme.Surface1
import de.mrozelot.schulplaner.ui.theme.Surface2
import de.mrozelot.schulplaner.ui.theme.subjectColor
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.roundToInt

private data class Slot(val date: LocalDate, val period: Int)

/** Alles, was eine Stunde zum Anzeigen braucht. */
private data class SlotInfo(
    val slot: Slot,
    val time: PeriodTime?,
    val subject: Subject?,
    val regular: Subject?,
    val change: LessonChange?,
    val room: String,
)

private enum class Emphasis { PAST, CURRENT, NEXT, NORMAL }

@Composable
fun TimetableScreen(
    vm: AppViewModel,
    now: LocalDateTime,
    onEdit: () -> Unit,
    showUndo: (String, ChangeUndo) -> Unit,
) {
    val subjects by vm.subjects.collectAsState()
    val lessons by vm.lessons.collectAsState()
    val times by vm.times.collectAsState()
    val changes by vm.changes.collectAsState()
    val entries by vm.entries.collectAsState()
    val scope = rememberCoroutineScope()
    val byId = subjects.associateBy { it.id }
    val today = now.toLocalDate()
    val defaultDay = if (today.dayOfWeek.value > 5) Dates.monday(today).plusWeeks(1) else today

    var mode by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf(defaultDay) }
    var panelOpen by remember { mutableStateOf(false) }
    var dragSubject by remember { mutableStateOf<Subject?>(null) }
    var dragPos by remember { mutableStateOf(Offset.Zero) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    val targets = remember { mutableStateMapOf<Slot, Rect>() }
    var pendingReplace by remember { mutableStateOf<Pair<Slot, Subject>?>(null) }
    var menuSlot by remember { mutableStateOf<Slot?>(null) }
    var panelRect by remember { mutableStateOf(Rect.Zero) }

    val periods = Schedule.periods(lessons, times)
    val timeOf = times.associateBy { it.period }
    val monday = Dates.monday(selected)
    // Nur Stunden, die gerade sichtbar sind, und nicht hinter dem Fächer-Fenster.
    fun hitTest(pos: Offset): Slot? {
        if (panelRect.contains(pos)) return null
        val mon = Dates.monday(selected)
        return targets.entries.firstOrNull { (slot, rect) ->
            val visible = if (mode == 0) slot.date == selected else slot.date >= mon && slot.date <= mon.plusDays(4)
            visible && rect.contains(pos)
        }?.key
    }
    val hover = if (dragSubject != null) hitTest(dragPos) else null

    fun info(slot: Slot): SlotInfo {
        val change = Schedule.changeAt(slot.date, slot.period, changes)
        val regularLesson: Lesson? = lessons.firstOrNull { it.weekday == slot.date.dayOfWeek.value && it.period == slot.period }
        val regular = regularLesson?.let { byId[it.subjectId] }
        val subject = Schedule.effectiveSubject(slot.date, slot.period, lessons, changes)?.let { byId[it] }
        val room = if (change == null) (regularLesson?.room ?: regular?.defaultRoom ?: "") else (subject?.defaultRoom ?: "")
        return SlotInfo(slot, timeOf[slot.period], subject, regular, change, room)
    }

    fun emphasis(i: SlotInfo): Emphasis {
        if (i.slot.date != today || i.time == null) return Emphasis.NORMAL
        val m = now.hour * 60 + now.minute
        if (m >= i.time.startMin && m < i.time.endMin) return Emphasis.CURRENT
        if (i.time.endMin <= m) return Emphasis.PAST
        val next = periods.mapNotNull { p -> timeOf[p]?.takeIf { it.startMin > m && Schedule.effectiveSubject(today, p, lessons, changes) != null } }
            .minByOrNull { it.startMin }
        return if (next?.period == i.slot.period) Emphasis.NEXT else Emphasis.NORMAL
    }

    val dropModifier: (Slot) -> Modifier = { slot ->
        Modifier
            .onGloballyPositioned { targets[slot] = it.boundsInRoot() }
            .combinedClickable(onClick = {}, onLongClick = { menuSlot = slot })
    }

    Box(Modifier.fillMaxSize().onGloballyPositioned { rootOrigin = it.positionInRoot() }) {
        Column(Modifier.fillMaxSize()) {
            ScreenTitle("Stundenplan", "${Dates.short(today)} · KW ${Dates.isoWeek(today)}") {
                TextButton(onClick = onEdit) { Text("Bearbeiten", color = Ink, fontWeight = FontWeight.Medium) }
            }
            Segmented(listOf("Tag", "Woche"), mode, { mode = it }, Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { selected = selected.minusWeeks(1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Woche zurück") }
                Text(
                    "KW ${Dates.isoWeek(monday)} · ${monday.dayOfMonth}.–${monday.plusDays(4).dayOfMonth}. ${Dates.short(monday.plusDays(4)).substringAfterLast(' ')}",
                    modifier = Modifier.weight(1f).clickable { selected = defaultDay },
                    fontSize = 14.sp, color = Muted, fontWeight = FontWeight.Medium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                IconButton(onClick = { selected = selected.plusWeeks(1) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Woche vor") }
            }

            if (periods.isEmpty()) {
                EmptyHint("Noch kein Stundenplan. Tippe oben auf „Bearbeiten“.", Modifier.padding(horizontal = 24.dp))
            } else if (mode == 0) {
                Row(Modifier.padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0..4).forEach { i ->
                        val d = monday.plusDays(i.toLong())
                        val sel = d == selected
                        Column(
                            Modifier.weight(1f).height(56.dp).clip(RoundedCornerShape(14.dp))
                                .background(if (sel) Ink else Surface1).clickable { selected = d },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(Dates.weekdayShort[i], fontSize = 12.sp, color = if (sel) Color.White else Muted)
                            Text("${d.dayOfMonth}", fontSize = 16.sp, fontWeight = if (d == today || sel) FontWeight.Bold else FontWeight.SemiBold, color = if (sel) Color.White else if (d == today) Ink else Muted)
                        }
                    }
                }
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 140.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    periods.forEach { p ->
                        val i = info(Slot(selected, p))
                        DayRow(i, emphasis(i), hover == i.slot, dropModifier(i.slot))
                    }
                }
            } else {
                WeekGrid(
                    monday = monday,
                    today = today,
                    now = now,
                    periods = periods,
                    info = { info(it) },
                    hover = hover,
                    dropModifier = dropModifier,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // „Stunde ändern“ und Fächer-Fenster
        if (periods.isNotEmpty() && !panelOpen) {
            Box(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 20.dp)
                    .shadow(6.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(Color.White)
                    .border(1.5.dp, Border, RoundedCornerShape(50)).clickable { panelOpen = true }
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            ) { Text("↑  Stunde ändern", fontSize = 14.sp, fontWeight = FontWeight.SemiBold) }
        }
        if (panelOpen) {
            Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .shadow(16.dp, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).background(Color.White)
                    .onGloballyPositioned { panelRect = it.boundsInRoot() }
                    .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).size(40.dp, 5.dp).clip(RoundedCornerShape(3.dp)).background(Border))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Fach in eine Stunde ziehen", fontSize = 17.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    TextButton(onClick = { panelOpen = false; panelRect = Rect.Zero }) { Text("Fertig", color = Ink) }
                }
                Text("Lange auf eine Stunde drücken: als ausgefallen markieren.", fontSize = 13.sp, color = Muted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    subjects.forEach { s ->
                        var origin by remember { mutableStateOf(Offset.Zero) }
                        val dragging = dragSubject?.id == s.id
                        Box(
                            Modifier.height(44.dp).clip(RoundedCornerShape(50))
                                .then(if (dragging) Modifier.dashedBorder(Border, 22.dp) else Modifier.border(1.5.dp, Border, RoundedCornerShape(50)))
                                .onGloballyPositioned { origin = it.positionInRoot() }
                                .pointerInput(s.id, mode, selected) {
                                    detectDragGestures(
                                        onDragStart = { o -> dragSubject = s; dragPos = origin + o },
                                        onDrag = { change, amount -> change.consume(); dragPos += amount },
                                        onDragEnd = {
                                            val hit = hitTest(dragPos)
                                            if (hit != null) pendingReplace = hit to s
                                            dragSubject = null
                                        },
                                        onDragCancel = { dragSubject = null },
                                    )
                                }
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(s.name, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = if (dragging) Color.Transparent else Ink)
                        }
                    }
                }
            }
        }
        dragSubject?.let { s ->
            Box(
                Modifier
                    .offset { IntOffset((dragPos.x - rootOrigin.x - 60.dp.toPx()).roundToInt(), (dragPos.y - rootOrigin.y - 30.dp.toPx()).roundToInt()) }
                    .shadow(12.dp, RoundedCornerShape(50)).clip(RoundedCornerShape(50)).background(Ink)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            ) { Text(s.name, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
        }
    }

    pendingReplace?.let { (slot, s) ->
        val i = info(slot)
        val old = i.subject
        AlertDialog(
            onDismissRequest = { pendingReplace = null },
            containerColor = Color.White,
            title = { Text("Stunde ersetzen?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("In der ${slot.period}. Stunde am ${Dates.short(slot.date)} ist dann ${s.name}${i.subject?.let { " statt ${it.name}" } ?: ""}.")
                    if (old != null) {
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Surface1).padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(old.name, color = Muted, textDecoration = TextDecoration.LineThrough)
                            Text("  →  ", fontWeight = FontWeight.Bold)
                            Text(s.name, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    Text("Gilt nur für diesen Tag. Der normale Stundenplan bleibt.", fontSize = 13.sp, color = Muted)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingReplace = null
                    scope.launch {
                        val undo = vm.replaceLesson(slot.date, slot.period, s.id)
                        showUndo("${slot.period}. Stunde geändert: ${s.name}${i.subject?.let { " statt ${it.name}" } ?: ""}.", undo)
                    }
                }) { Text("Ersetzen", color = Ink, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { pendingReplace = null }) { Text("Abbrechen", color = Muted) } },
        )
    }

    menuSlot?.let { slot ->
        val i = info(slot)
        val subj = i.subject
        AlertDialog(
            onDismissRequest = { menuSlot = null },
            containerColor = Color.White,
            title = { Text("${slot.period}. Stunde · ${Dates.short(slot.date)}") },
            text = { Text(i.subject?.name ?: if (i.change?.cancelled == true) "Fällt aus" else "Frei") },
            confirmButton = {
                Column(horizontalAlignment = Alignment.End) {
                    if (i.change?.cancelled != true && subj != null) {
                        TextButton(onClick = {
                            menuSlot = null
                            scope.launch {
                                val name = subj.name
                                val undo = vm.cancelLesson(slot.date, slot.period)
                                val moved = undo.movedOriginals.mapNotNull { o -> entries.firstOrNull { it.id == o.id } }
                                val target = undo.movedOriginals.firstOrNull()?.let { o ->
                                    Schedule.nextLessonDate(subj.id, slot.date.atTime(23, 59), lessons, times, changes + LessonChange(date = slot.date.toEpochDay(), period = slot.period, cancelled = true))
                                }
                                val msg = if (moved.isNotEmpty() && target != null) {
                                    "$name fällt aus. „${moved.first().title}“ ist jetzt bis ${Dates.weekdayShort(target)} fällig."
                                } else {
                                    "$name fällt aus."
                                }
                                showUndo(msg, undo)
                            }
                        }) { Text("Stunde fällt aus", color = Ink) }
                    }
                    if (i.change != null) {
                        TextButton(onClick = { vm.clearChange(slot.date, slot.period); menuSlot = null }) { Text("Änderung zurücknehmen", color = Ink) }
                    }
                }
            },
            dismissButton = { TextButton(onClick = { menuSlot = null }) { Text("Abbrechen", color = Muted) } },
        )
    }
}

@Composable
private fun DayRow(i: SlotInfo, emphasis: Emphasis, hovered: Boolean, base: Modifier) {
    val shape = RoundedCornerShape(if (emphasis == Emphasis.CURRENT) 20.dp else 16.dp)
    val timeText = i.time?.let { "${Dates.time(it.startMin)}–${Dates.time(it.endMin)}" } ?: ""
    val details = listOf(timeText, i.room.let { r -> if (r.isBlank()) "" else if (r.first().isDigit()) "Raum $r" else r }, i.subject?.teacherShort ?: "")
        .filter { it.isNotBlank() }.joinToString(" · ")
    val hoverMod = if (hovered) Modifier.dashedBorder(Ink, 18.dp, 2.5.dp) else Modifier
    val color = subjectColor(i.subject?.color)
    val s = i.subject

    when {
        i.change?.cancelled == true -> Row(
            base.then(hoverMod).fillMaxWidth().dashedBorder(Border, 16.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${i.slot.period}", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Muted, modifier = Modifier.width(24.dp))
            Column(Modifier.weight(1f)) {
                Text(i.regular?.name ?: "Stunde", fontSize = 16.sp, color = Muted, textDecoration = TextDecoration.LineThrough)
                Text(timeText, fontSize = 13.sp, color = Muted)
            }
            Badge("Fällt aus", dark = false)
        }

        i.change != null -> Column(
            base.then(hoverMod).fillMaxWidth().clip(shape).background(Color.White).stripes(Surface2)
                .border(2.dp, Ink, shape).padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${i.slot.period}. Stunde", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Muted, modifier = Modifier.weight(1f))
                Badge("⇄ Geändert", dark = true)
            }
            Text(i.subject?.name ?: "Stunde", fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Row {
                Text(listOf(timeText, "statt ").filter { it.isNotBlank() }.joinToString(" · "), fontSize = 14.sp, color = Muted)
                Text(i.regular?.name ?: "frei", fontSize = 14.sp, color = Muted, textDecoration = TextDecoration.LineThrough)
            }
        }

        s == null -> Row(
            base.then(hoverMod).fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${i.slot.period}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Muted, modifier = Modifier.width(24.dp))
            Text("frei", fontSize = 14.sp, color = Muted)
        }

        emphasis == Emphasis.CURRENT -> Column(
            base.then(hoverMod).fillMaxWidth().clip(shape).background(if (s.color != null) color.dark else Ink).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${i.slot.period}. Stunde · Jetzt", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = OnDarkMuted, modifier = Modifier.weight(1f))
            }
            Text(s.name, fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color.White, letterSpacing = (-0.5).sp)
            if (details.isNotBlank()) Text(details, fontSize = 15.sp, color = OnDarkMuted)
        }

        emphasis == Emphasis.NEXT -> Column(
            base.then(hoverMod).fillMaxWidth().clip(shape).background(if (s.color != null) color.tint else Surface2).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("${i.slot.period}. Stunde · Als Nächstes", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Muted)
            Text(s.name, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            if (details.isNotBlank()) Text(details, fontSize = 14.sp, color = Muted)
        }

        emphasis == Emphasis.PAST -> Row(
            base.then(hoverMod).fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${i.slot.period}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Muted, modifier = Modifier.width(24.dp))
            Text("${s.name} · $timeText", fontSize = 14.sp, color = Muted)
        }

        else -> Column(base.then(hoverMod).fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${i.slot.period}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Muted, modifier = Modifier.width(24.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SubjectDot(i.subject)
                        if (s.color != null) Spacer(Modifier.width(6.dp))
                        Text(s.name, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                    }
                    if (details.isNotBlank()) Text(details, fontSize = 13.sp, color = Muted)
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
        }
    }
}

@Composable
private fun Badge(text: String, dark: Boolean) {
    Text(
        text,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = if (dark) Color.White else Ink,
        modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(if (dark) Ink else Surface2).padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@Composable
private fun WeekGrid(
    monday: LocalDate,
    today: LocalDate,
    now: LocalDateTime,
    periods: List<Int>,
    info: (Slot) -> SlotInfo,
    hover: Slot?,
    dropModifier: (Slot) -> Modifier,
    modifier: Modifier,
) {
    Column(modifier.verticalScroll(rememberScrollState()).padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 140.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Spacer(Modifier.width(40.dp))
            (0..4).forEach { i ->
                val d = monday.plusDays(i.toLong())
                val isToday = d == today
                Column(
                    Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(12.dp)).background(if (isToday) Ink else Color.Transparent),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(Dates.weekdayShort[i], fontSize = 11.sp, color = if (isToday) Color.White else Muted)
                    Text("${d.dayOfMonth}", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (isToday) Color.White else Muted)
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        periods.forEach { p ->
            Row(Modifier.padding(bottom = 5.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                val t = info(Slot(monday, p)).time
                Column(Modifier.width(40.dp).height(64.dp), verticalArrangement = Arrangement.Center) {
                    Text("$p.", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Muted)
                    if (t != null) Text(Dates.time(t.startMin), fontSize = 11.sp, color = Muted)
                }
                (0..4).forEach { d ->
                    val slot = Slot(monday.plusDays(d.toLong()), p)
                    val i = info(slot)
                    val m = now.hour * 60 + now.minute
                    val current = slot.date == today && i.time != null && m >= i.time.startMin && m < i.time.endMin
                    WeekCell(i, current, hover == slot, dropModifier(slot).weight(1f))
                }
            }
        }
    }
}

@Composable
private fun WeekCell(i: SlotInfo, current: Boolean, hovered: Boolean, modifier: Modifier) {
    val shape = RoundedCornerShape(12.dp)
    val c = subjectColor(i.subject?.color)
    val hoverMod = if (hovered) Modifier.dashedBorder(Ink, 12.dp, 2.5.dp) else Modifier
    val base = modifier.height(64.dp).then(hoverMod)
    val s = i.subject
    when {
        i.change?.cancelled == true -> Column(base.dashedBorder(Border, 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(i.regular?.let { shortName(it.name) } ?: "–", fontSize = 13.sp, color = Muted, textDecoration = TextDecoration.LineThrough)
            Text("fällt aus", fontSize = 9.sp, color = Muted)
        }

        i.change != null -> Box(base.clip(shape).background(Color.White).stripes(Surface2).border(2.dp, Ink, shape)) {
            Text("⇄", fontSize = 10.sp, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp))
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(i.subject?.let { shortName(it.name) } ?: "–", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text(i.regular?.let { shortName(it.name) } ?: "frei", fontSize = 10.sp, color = Muted, textDecoration = TextDecoration.LineThrough)
            }
        }

        s == null -> Box(base)

        else -> Column(
            base.clip(shape).background(
                when {
                    current -> if (s.color != null) c.dark else Ink
                    s.color != null -> c.tint
                    else -> Surface1
                },
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(shortName(s.name), fontSize = 14.sp, fontWeight = if (current) FontWeight.Bold else FontWeight.SemiBold, color = if (current) Color.White else Ink)
            if (i.room.isNotBlank()) Text(i.room, fontSize = 10.sp, color = if (current) OnDarkMuted else Muted, maxLines = 1)
        }
    }
}
