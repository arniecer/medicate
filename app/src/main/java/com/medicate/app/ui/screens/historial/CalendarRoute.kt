package com.medicate.app.ui.screens.historial

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.medicate.app.viewmodel.CalendarViewModel

@Composable
fun CalendarRoute(profileId: Long) {

    val vm: CalendarViewModel = viewModel(
        key = "calendar_$profileId",
        factory = object : ViewModelProvider.Factory {
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                if (modelClass.isAssignableFrom(CalendarViewModel::class.java)) {
                    @Suppress("UNCHECKED_CAST")
                    return CalendarViewModel(profileId) as T
                }
                throw IllegalArgumentException("Unknown ViewModel class")
            }
        }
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