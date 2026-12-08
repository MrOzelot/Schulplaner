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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import de.mrozelot.schulplaner.ui.theme.Border
import de.mrozelot.schulplaner.ui.theme.Ink
import de.mrozelot.schulplaner.ui.theme.Muted
import de.mrozelot.schulplaner.ui.theme.OnDarkMuted
import de.mrozelot.schulplaner.ui.theme.Surface2

@Composable
fun OnboardingStartScreen(onPhoto: () -> Unit, onManual: () -> Unit, onLater: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 72.dp, bottom = 24.dp)) {
        Box(Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)).background(Ink), contentAlignment = Alignment.Center) {
            Text("✓", color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        }
        Text("Willkommen im Schulplaner", fontSize = 32.sp, fontWeight = FontWeight.Bold, lineHeight = 38.sp, modifier = Modifier.padding(top = 24.dp))
        Text(
            "Damit die App weiß, welches Fach gerade dran ist, braucht sie einmal deinen Stundenplan.",
            fontSize = 16.sp, color = Muted, lineHeight = 24.sp, modifier = Modifier.padding(top = 12.dp),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
            OptionCard("Stundenplan fotografieren", "Foto oder Screenshot – Fächer, Zeiten, Räume und Kürzel werden erkannt", dark = true, onClick = onPhoto)
            OptionCard("Selbst eintragen", "Erst deine Fächer, dann den Stundenplan", dark = false, onClick = onManual)
        }
        TextButton(onClick = onLater, modifier = Modifier.align(Alignment.CenterHorizontally)) { Text("Später machen", color = Muted) }
    }
}

@Composable
private fun OptionCard(title: String, text: String, dark: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(if (dark) Ink else Color.White)
            .then(if (dark) Modifier else Modifier.border(1.5.dp, Border, shape))
            .clickable(onClick = onClick).padding(20.dp),
    ) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = if (dark) Color.White else Ink)
        Text(text, fontSize = 14.sp, color = if (dark) OnDarkMuted else Muted, modifier = Modifier.padding(top = 4.dp))
    }
}

private val COMMON_SUBJECTS = listOf(
    "Mathe", "Deutsch", "Englisch", "Biologie", "Physik", "Chemie", "Geschichte", "Erdkunde", "Politik",
    "Kunst", "Musik", "Sport", "Religion", "Ethik", "Französisch", "Latein", "Spanisch", "Informatik",
)

@Composable
fun PickSubjectsScreen(vm: AppViewModel, onBack: () -> Unit, onNext: () -> Unit) {
    val existing by vm.subjects.collectAsState()
    val selected = remember { mutableStateListOf<String>() }
    val extra = remember { mutableStateListOf<String>() }
    var custom by remember { mutableStateOf("") }
    val existingNames = existing.map { it.name }

    Column(Modifier.fillMaxSize().imePadding()) {
        BackBar(onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
            Text("Deine Fächer", fontSize = 28.sp, fontWeight = FontWeight.Bold)
            Text("Tippe an, was du hast, oder füge eigene hinzu.", fontSize = 15.sp, color = Muted, modifier = Modifier.padding(top = 6.dp, bottom = 20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(custom, { custom = it }, placeholder = { Text("Eigenes Fach, z. B. Informatik") }, singleLine = true, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp))
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { if (custom.isNotBlank()) { extra.add(custom.trim()); selected.add(custom.trim()); custom = "" } },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Color.White),
                ) { Text("+", fontSize = 20.sp) }
            }
            Spacer(Modifier.height(20.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                (existingNames + COMMON_SUBJECTS + extra).distinct().forEach { name ->
                    val isSel = name in selected || name in existingNames
                    Pill(if (isSel) "✓ $name" else name, selected = isSel, onClick = {
                        if (name in existingNames) return@Pill
                        if (name in selected) selected.remove(name) else selected.add(name)
                    })
                }
            }
        }
        Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${selected.size + existingNames.size} Fächer ausgewählt", fontSize = 13.sp, color = Muted, modifier = Modifier.padding(bottom = 12.dp))
            BigButton("Weiter zum Stundenplan", onClick = { vm.addSubjects(selected.toList()); onNext() })
        }
    }
}

@Composable
fun SmallTag(text: String) {
    Text(text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Surface2).padding(horizontal = 6.dp, vertical = 2.dp))
}
