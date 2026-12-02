package com.medicate.app.ui.screens.tratamientos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.medicate.app.ui.theme.MedicateTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

// days: 1 = lunes ... 7 = domingo
// prescriptionUntil: fecha en formato 2026-12-31, o null si no hay
data class NewMedication(
    val name: String,
    val dose: String,
    val quantity: String,
    val times: List<String>,
    val days: Set<Int>,
    val prescriptionUntil: String?,
    val renewalReminder: Boolean
)

private val dayLabels = listOf("L", "M", "X", "J", "V", "S", "D")

private fun formatDate(iso: String): String =
    LocalDate.parse(iso).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddMedicationScreen(onSave: (NewMedication) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var dose by rememberSaveable { mutableStateOf("") }
    var quantity by rememberSaveable { mutableStateOf("") }
    var times by rememberSaveable { mutableStateOf(listOf<String>()) }
    var days by rememberSaveable { mutableStateOf(setOf<Int>()) }
    var showTimePicker by rememberSaveable { mutableStateOf(false) }
    var prescriptionUntil by rememberSaveable { mutableStateOf<String?>(null) }
    var renewalReminder by rememberSaveable { mutableStateOf(false) }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Añadir medicamento")

        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Nombre") },
            placeholder = { Text("Ej. Enalapril") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = dose,
            onValueChange = { dose = it },
            label = { Text("Dosis") },
            placeholder = { Text("Ej. 1 comprimido (10 mg)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = quantity,
            onValueChange = { quantity = it },
            label = { Text("Cantidad") },
            placeholder = { Text("Ej. 28") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )

        Text("Horarios")
        if (times.isEmpty()) {
            Text("Aún no hay horarios")
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            times.forEach { time ->
                AssistChip(
                    onClick = { times = times - time },
                    label = { Text("$time  ✕") }
                )
            }
        }
        OutlinedButton(onClick = { showTimePicker = true }) {
            Text("+ Añadir")
        }

        Text("Días de la semana")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            dayLabels.forEachIndexed { index, label ->
                val day = index + 1
                FilterChip(
                    selected = day in days,
                    onClick = { days = if (day in days) days - day else days + day },
                    label = { Text(label) }
                )
            }
        }

        Text("Receta hasta")
        OutlinedButton(onClick = { showDatePicker = true }) {
            Text(prescriptionUntil?.let { formatDate(it) } ?: "Elegir fecha")
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = renewalReminder,
                onCheckedChange = { renewalReminder = it }
            )
            Text("Avisarme de la renovación de la receta")
        }

        Button(
            onClick = {
                onSave(
                    NewMedication(
                        name = name.trim(),
                        dose = dose.trim(),
                        quantity = quantity.trim(),
                        times = times,
                        days = days,
                        prescriptionUntil = prescriptionUntil,
                        renewalReminder = renewalReminder
                    )
                )
            },
            enabled = name.isNotBlank(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Guardar medicamento")
        }
    }

    if (showTimePicker) {
        val timeState = rememberTimePickerState(
            initialHour = 8,
            initialMinute = 0,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val time = "%02d:%02d".format(timeState.hour, timeState.minute)
                    if (time !in times) times = (times + time).sorted()
                    showTimePicker = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancelar") }
            },
            text = { TimePicker(state = timeState) }
        )
    }

    if (showDatePicker) {
        val dateState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    dateState.selectedDateMillis?.let { millis ->
                        prescriptionUntil = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                            .toString()
                    }
                    showDatePicker = false
                }) { Text("Aceptar") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancelar") }
            }
        ) {
            DatePicker(state = dateState)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AddMedicationScreenPreview() {
    MedicateTheme {
        AddMedicationScreen(onSave = {})
    }
}