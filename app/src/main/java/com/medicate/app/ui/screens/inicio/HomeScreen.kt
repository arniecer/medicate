package com.medicate.app.ui.screens.inicio

import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.medicate.app.ui.theme.MedicateTheme
import java.time.LocalTime
import java.time.format.TextStyle

@Composable
fun HomeScreen(
    profileName: String,
    selectedDay: LocalDate,
    doses: List<DoseUi>,
    onDayChange: (LocalDate) -> Unit,
    onToggleDose: (Long) -> Unit,
    onSettings: () -> Unit,
    loading: Boolean = false,
    saving: Boolean = false
) {
    val takenCount = doses.count() { it.taken }
    val locale = LocalConfiguration.current.locales.get(0)
    val dayTitle = selectedDay.format(DateTimeFormatter.ofPattern("EEE d MMM", locale))
    val title = if (selectedDay == LocalDate.now()) "Hoy · $dayTitle" else dayTitle

    Column(Modifier.padding(horizontal = 16.dp)) {
        // Cabezera: usuario activo + ajustes
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Usuario activo",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(profileName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(onClick = onSettings) { Text("Ajustes") }
        }

        WeekStrip(selectedDay, onDayChange)

        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text("$takenCount de ${doses.size} tomadas",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { if (doses.isEmpty()) 0f else takenCount / doses.size.toFloat() },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        if (doses.isEmpty() && !loading) {
            Text(
                "No hay tomas para este día",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(doses, key = { it.id }) { dose ->
                DoseCard(dose, enabled = !saving && dose.estado == "pendiente", onToggle = { onToggleDose(dose.id) })
            }
        }
    }
}
@Composable
private fun WeekStrip(selectedDay: LocalDate, onDayChange: (LocalDate) -> Unit){
    val monday = selectedDay.minusDays((selectedDay.dayOfWeek.value - 1).toLong())
    val locale = LocalConfiguration.current.locales.get(0)
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for (i in 0L .. 6L){
            val date = monday.plusDays(i)
            val selected = date == selectedDay
            Surface(
                onClick = { onDayChange(date) },
                modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.small,
                color = if (selected) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.surface,
                contentColor = if (selected) MaterialTheme.colorScheme.onPrimary
                else MaterialTheme.colorScheme.onSurface
            ){
                Column(
                    modifier = Modifier.padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale).take(3),
                        style = MaterialTheme.typography.labelSmall,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun DoseCard(dose: DoseUi, enabled: Boolean, onToggle: () -> Unit){
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                dose.time.format(DateTimeFormatter.ofPattern("HH:mm")),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "${dose.medicationName} · ${dose.detail}" + if (dose.estado == "omitida") " · Omitida" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Checkbox(checked = dose.taken, enabled = enabled, onCheckedChange = { onToggle() })
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomePreview() {
    MedicateTheme {
        HomeScreen(
            profileName = "Ana Martín",
            selectedDay = LocalDate.now(),
            doses = listOf(
                DoseUi(1, LocalTime.of(8, 0), "Metformina 850 mg", "1 comprimido · desayuno", true),
                DoseUi(2, LocalTime.of(14, 0), "Enalapril 10 mg", "1 comprimido", false)
            ),
            onDayChange = {}, onToggleDose = {}, onSettings = {}
        )
    }
}