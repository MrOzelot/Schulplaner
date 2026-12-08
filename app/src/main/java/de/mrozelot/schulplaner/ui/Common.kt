package de.mrozelot.schulplaner.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.mrozelot.schulplaner.data.Subject
import de.mrozelot.schulplaner.ui.theme.Border
import de.mrozelot.schulplaner.ui.theme.Ink
import de.mrozelot.schulplaner.ui.theme.Muted
import de.mrozelot.schulplaner.ui.theme.Surface2
import de.mrozelot.schulplaner.ui.theme.subjectColor
import java.time.LocalDate

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier = modifier,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = Muted,
        letterSpacing = 0.8.sp,
    )
}

@Composable
fun ScreenTitle(title: String, subtitle: String?, modifier: Modifier = Modifier, action: @Composable (() -> Unit)? = null) {
    Row(
        modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 24.dp, bottom = 8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Column(Modifier.weight(1f)) {
            if (subtitle != null) Text(subtitle, fontSize = 14.sp, color = Muted, fontWeight = FontWeight.Medium)
            Text(title, fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
        }
        if (action != null) action()
    }
}

@Composable
fun BackBar(title: String? = null, onBack: () -> Unit, trailing: @Composable (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Zurück") }
        if (title != null) Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        else Spacer(Modifier.weight(1f))
        if (trailing != null) trailing()
    }
}

@Composable
fun SubjectDot(subject: Subject?, size: Dp = 8.dp) {
    val c = subjectColor(subject?.color)
    if (subject?.color == null) return
    Box(Modifier.size(size).clip(CircleShape).background(c.solid))
}

/** Auswahl-Knopf (Pille). Ausgewählt = schwarz gefüllt. */
@Composable
fun Pill(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, height: Dp = 44.dp) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .height(height)
            .clip(shape)
            .background(if (selected) Ink else Color.White)
            .border(1.5.dp, if (selected) Ink else Border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (selected) Color.White else Ink, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}

@Composable
fun BigButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.fillMaxWidth().height(56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Color.White),
    ) { Text(text, fontSize = 17.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, Border),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Ink),
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
}

/** Zwei-Wege-Umschalter wie „Tag | Woche“. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Surface2).padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        options.forEachIndexed { i, label ->
            val sel = i == selected
            Box(
                Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(10.dp))
                    .background(if (sel) Color.White else Color.Transparent)
                    .clickable { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(label, fontSize = 14.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium, color = if (sel) Ink else Muted)
            }
        }
    }
}

@Composable
fun SettingRow(label: String, value: String, sub: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 13.sp, color = Muted)
            Text(value.ifBlank { "–" }, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            if (sub != null) Text(sub, fontSize = 13.sp, color = Muted)
        }
        Text("›", fontSize = 22.sp, color = Muted)
    }
}

@Composable
fun EmptyHint(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier = modifier.fillMaxWidth().padding(vertical = 24.dp), textAlign = TextAlign.Center, color = Muted, fontSize = 15.sp)
}

/** Gestrichelter Rahmen (ausgefallene Stunde, Ablageziel). */
fun Modifier.dashedBorder(color: Color, radius: Dp, width: Dp = 1.5.dp): Modifier = drawBehind {
    drawRoundRect(
        color = color,
        cornerRadius = CornerRadius(radius.toPx()),
        style = Stroke(width = width.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))),
    )
}

/** Diagonale Streifen als Hintergrund (geänderte Stunde). */
fun Modifier.stripes(color: Color): Modifier = drawBehind {
    val step = 12.dp.toPx()
    val w = 5.dp.toPx()
    var x = -size.height
    while (x < size.width) {
        drawLine(color, Offset(x, size.height), Offset(x + size.height, 0f), strokeWidth = w)
        x += step
    }
}

fun pickDate(context: Context, initial: LocalDate, onPicked: (LocalDate) -> Unit) {
    DatePickerDialog(
        context,
        { _, y, m, d -> onPicked(LocalDate.of(y, m + 1, d)) },
        initial.year,
        initial.monthValue - 1,
        initial.dayOfMonth,
    ).show()
}

fun pickTime(context: Context, initialMinutes: Int, onPicked: (Int) -> Unit) {
    TimePickerDialog(context, { _, h, m -> onPicked(h * 60 + m) }, initialMinutes / 60, initialMinutes % 60, true).show()
}

/** Kurzform eines Fachnamens für die Wochenansicht. */
fun shortName(name: String): String {
    val known = mapOf(
        "mathe" to "Ma", "mathematik" to "Ma", "deutsch" to "Deu", "englisch" to "Eng", "biologie" to "Bio",
        "geschichte" to "Ges", "sport" to "Sp", "kunst" to "Ku", "musik" to "Mu", "religion" to "Rel",
        "physik" to "Ph", "chemie" to "Ch", "erdkunde" to "Ek", "geographie" to "Geo", "politik" to "Pol",
        "ethik" to "Eth", "französisch" to "Fr", "latein" to "Lat", "informatik" to "Inf", "spanisch" to "Spa",
    )
    return known[name.trim().lowercase()] ?: name.trim().take(4)
}

@Composable
fun SmallSpacer(h: Dp = 8.dp) = Spacer(Modifier.height(h))

@Composable
fun HSpacer(w: Dp = 8.dp) = Spacer(Modifier.width(w))
