package com.medicate.app.ui.screens.historial

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.medicate.app.viewmodel.CalendarViewModel

@Composable
fun CalendarRoute(profileId: Long) {
    // La key evita reutilizar datos de otro perfil
    val vm: CalendarViewModel = viewModel(
        key = "calendar-$profileId",
        factory = viewModelFactory { initializer { CalendarViewModel(profileId) } }
    )

    val month by vm.month.collectAsStateWithLifecycle()
    val doseCounts by vm.doseCounts.collectAsStateWithLifecycle()
    val selectedDay by vm.selectedDay.collectAsStateWithLifecycle()
    val selectedDoses by vm.selectedDoses.collectAsStateWithLifecycle()

    CalendarScreen(
        month = month,
        doseCounts = doseCounts,
        selectedDay = selectedDay,
        selectedDoses = selectedDoses,
        onPreviousMonth = vm::previousMonth,
        onNextMonth = vm::nextMonth,
        onDayClick = vm::selectDay
    )
}