package com.medicate.app.ui.screens.historial

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.medicate.app.ui.components.DoseCard
import com.medicate.app.ui.screens.inicio.DoseUi
import com.medicate.app.ui.theme.MedicateTheme
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

@Composable
fun CalendarScreen(
    month: YearMonth,
    doseCounts: Map<LocalDate, Int>,
    selectedDay: LocalDate?,
    selectedDoses: List<DoseUi>,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onDayClick: (LocalDate) -> Unit,
    loading: Boolean = false
) {
    val locale = LocalConfiguration.current.locales.get(0)
    val monthName = month.month.getDisplayName(TextStyle.FULL, locale)
        .replaceFirstChar { it.uppercase() }

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        // Cabecera: flechas + mes
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPreviousMonth) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Mes anterior")
            }
            Text(
                text = "$monthName ${month.year}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onNextMonth) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Mes siguiente")
            }
        }

        Spacer(Modifier.height(8.dp))

        // Nombres de los días de la semana (lunes a domingo)
        Row(Modifier.fillMaxWidth()) {
            for (i in 0..6) {
                Text(
                    text = DayOfWeek.MONDAY.plus(i.toLong()).getDisplayName(TextStyle.SHORT, locale).take(3),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(4.dp))

        // Cuadrícula: huecos vacíos al principio + los días del mes
        val offset = month.atDay(1).dayOfWeek.value - 1
        val cells: List<LocalDate?> =
            List(offset) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }

        val today = LocalDate.now()
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            cells.chunked(7).forEach { week ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    week.forEach { date ->
                        DayCell(
                            date = date,
                            count = date?.let { doseCounts[it] } ?: 0,
                            isToday = date == today,
                            isSelected = date != null && date == selectedDay,
                            onClick = { date?.let(onDayClick) }
                        )
                    }
                    repeat(7 - week.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        // Panel con las tomas del día abierto
        if (selectedDay != null) {
            Spacer(Modifier.height(16.dp))
            Text(
                text = selectedDay.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", locale))
                    .replaceFirstChar { it.uppercase() },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            if (selectedDoses.isEmpty() && !loading) {
                Text(
                    "No hay tomas este día",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    selectedDoses.forEach { dose ->
                        DoseCard(dose, onToggle = null)
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.DayCell(
    date: LocalDate?,
    count: Int,
    isToday: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    if (date == null) {
        Spacer(Modifier.weight(1f).height(64.dp))
        return
    }
    Surface(
        onClick = onClick,
        modifier = Modifier.weight(1f).height(64.dp),
        shape = MaterialTheme.shapes.small,
        color = if (isSelected) MaterialTheme.colorScheme.surfaceVariant
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isToday || isSelected) 2.dp else 1.dp,
            color = if (isToday || isSelected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(
            modifier = Modifier.padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
            )
            Spacer(Modifier.height(4.dp))
            repeat(minOf(count, 3)) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .width(16.dp)
                        .height(3.dp)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant)
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun CalendarPreview() {
    val month = YearMonth.now()
    MedicateTheme {
        CalendarScreen(
            month = month,
            doseCounts = (1..month.lengthOfMonth())
                .associate { month.atDay(it) to (it % 4) }
                .filterValues { it > 0 },
            selectedDay = LocalDate.now(),
            selectedDoses = listOf(
                DoseUi(1, LocalTime.of(8, 0), "Metformina 850 mg", "1 comprimido · desayuno", true)
            ),
            onPreviousMonth = {},
            onNextMonth = {},
            onDayClick = {}
        )
    }
}