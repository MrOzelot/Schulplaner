package de.mrozelot.schulplaner.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Ink = Color(0xFF111111)
val Muted = Color(0xFF6B6B6B)
val Line = Color(0xFFECECEC)
val Border = Color(0xFFDCDCDC)
val Surface2 = Color(0xFFF2F2F2)
val Surface1 = Color(0xFFF5F5F5)
val OnDarkMuted = Color(0xFFBDBDBD)

/** Fachfarbe: kräftig (Punkte), dunkel (Flächen mit weißer Schrift), hell (Hintergründe). */
data class SubjectColor(val key: String, val label: String, val solid: Color, val dark: Color, val tint: Color)

val SubjectColors = listOf(
    SubjectColor("blau", "Blau", Color(0xFF0090FF), Color(0xFF0D74CE), Color(0xFFE6F4FE)),
    SubjectColor("indigo", "Indigo", Color(0xFF3E63DD), Color(0xFF3A5BC7), Color(0xFFEDF2FE)),
    SubjectColor("lila", "Lila", Color(0xFF8E4EC6), Color(0xFF8145B5), Color(0xFFF4EEFB)),
    SubjectColor("pink", "Pink", Color(0xFFD6409F), Color(0xFFC2298A), Color(0xFFFEEEF8)),
    SubjectColor("rot", "Rot", Color(0xFFE5484D), Color(0xFFCE2C31), Color(0xFFFEEBEC)),
    SubjectColor("orange", "Orange", Color(0xFFF76B15), Color(0xFFCC4E00), Color(0xFFFFEFD6)),
    SubjectColor("gelb", "Gelb", Color(0xFFFFC53D), Color(0xFFAB6400), Color(0xFFFFF7C2)),
    SubjectColor("gruen", "Grün", Color(0xFF30A46C), Color(0xFF218358), Color(0xFFE6F6EB)),
    SubjectColor("tuerkis", "Türkis", Color(0xFF12A594), Color(0xFF067A6F), Color(0xFFE0F8F3)),
    SubjectColor("braun", "Braun", Color(0xFFA18072), Color(0xFF7D5E54), Color(0xFFF6EEEA)),
    SubjectColor("grau", "Grau", Color(0xFF8B8D98), Color(0xFF60646C), Color(0xFFF0F0F3)),
)

val StandardColor = SubjectColor("std", "Standard", Ink, Ink, Surface2)

fun subjectColor(key: String?): SubjectColor = SubjectColors.firstOrNull { it.key == key } ?: StandardColor

@Composable
fun SchulplanerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Ink,
            onPrimary = Color.White,
            secondary = Ink,
            onSecondary = Color.White,
            background = Color.White,
            onBackground = Ink,
            surface = Color.White,
            onSurface = Ink,
            surfaceVariant = Surface2,
            onSurfaceVariant = Muted,
            outline = Border,
            outlineVariant = Line,
            surfaceContainer = Color.White,
            surfaceContainerHigh = Color.White,
            surfaceContainerHighest = Surface2,
            surfaceContainerLow = Color.White,
        ),
        content = content,
    )
}
