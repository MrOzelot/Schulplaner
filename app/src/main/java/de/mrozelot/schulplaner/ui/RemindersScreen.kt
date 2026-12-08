package de.mrozelot.schulplaner.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.mrozelot.schulplaner.AppViewModel
import de.mrozelot.schulplaner.domain.Dates
import de.mrozelot.schulplaner.reminders.Notifications
import de.mrozelot.schulplaner.ui.theme.Ink
import de.mrozelot.schulplaner.ui.theme.Line
import de.mrozelot.schulplaner.ui.theme.Muted
import de.mrozelot.schulplaner.ui.theme.Surface2

@Composable
fun RemindersScreen(vm: AppViewModel, onRequestPermission: () -> Unit) {
    val context = LocalContext.current
    val s = vm.reminderSettings
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenTitle("Erinnerungen", "Einstellungen")
        Column(Modifier.padding(horizontal = 24.dp)) {
            if (!Notifications.canPost(context)) {
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                    Text("Benachrichtigungen sind ausgeschaltet. Ohne sie kommen keine Erinnerungen.", fontSize = 14.sp, color = Muted)
                    Button(
                        onClick = onRequestPermission,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Color.White),
                        modifier = Modifier.padding(top = 8.dp),
                    ) { Text("Erlauben") }
                }
            }
            SectionLabel("Hausaufgaben", Modifier.padding(top = 16.dp, bottom = 4.dp))
            ToggleRow("Am Vortag erinnern", s.homeworkEnabled) { vm.updateReminders(s.copy(homeworkEnabled = it)) }
            TimeRow("Uhrzeit", s.homeworkMinutes) { pickTime(context, s.homeworkMinutes) { m -> vm.updateReminders(s.copy(homeworkMinutes = m)) } }

            SectionLabel("Klausuren", Modifier.padding(top = 24.dp, bottom = 4.dp))
            ToggleRow("1 Woche vorher", s.examWeek) { vm.updateReminders(s.copy(examWeek = it)) }
            ToggleRow("3 Tage vorher", s.exam3Days) { vm.updateReminders(s.copy(exam3Days = it)) }
            ToggleRow("1 Tag vorher", s.exam1Day) { vm.updateReminders(s.copy(exam1Day = it)) }
            TimeRow("Uhrzeit", s.examMinutes) { pickTime(context, s.examMinutes) { m -> vm.updateReminders(s.copy(examMinutes = m)) } }

            SectionLabel("Morgens", Modifier.padding(top = 24.dp, bottom = 4.dp))
            ToggleRow("Tagesübersicht", s.morningEnabled, "Was heute fällig ist, um ${Dates.time(s.morningMinutes)}") { vm.updateReminders(s.copy(morningEnabled = it)) }
            if (s.morningEnabled) {
                TimeRow("Uhrzeit", s.morningMinutes) { pickTime(context, s.morningMinutes) { m -> vm.updateReminders(s.copy(morningMinutes = m)) } }
            }
            Text(
                "Jeder Eintrag kann seine Erinnerung einzeln ausschalten.",
                fontSize = 13.sp, color = Muted, modifier = Modifier.padding(top = 16.dp, bottom = 32.dp),
            )
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, sub: String? = null, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            if (sub != null) Text(sub, fontSize = 13.sp, color = Muted)
        }
        Switch(checked, onChange, colors = SwitchDefaults.colors(checkedTrackColor = Ink, checkedThumbColor = Color.White, uncheckedTrackColor = Surface2))
    }
    HorizontalDivider(color = Line)
}

@Composable
private fun TimeRow(label: String, minutes: Int, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Text(
            Dates.time(minutes),
            fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 4.dp),
        )
    }
    HorizontalDivider(color = Line)
}
