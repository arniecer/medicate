package com.medicate.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medicate.app.ui.screens.inicio.DoseUi
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

class CalendarViewModel(private val profileId: Long) : ViewModel() {

    private val _month = MutableStateFlow(YearMonth.now())
    val month: StateFlow<YearMonth> = _month.asStateFlow()

    // Día abierto debajo del calendario (null = ninguno)
    private val _selectedDay = MutableStateFlow<LocalDate?>(LocalDate.now())
    val selectedDay: StateFlow<LocalDate?> = _selectedDay.asStateFlow()

    // TEMPORAL: datos de prueba. Se sustituirán por consultas de Room.
    val doseCounts: StateFlow<Map<LocalDate, Int>> = _month
        .map { fakeCounts(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val selectedDoses: StateFlow<List<DoseUi>> = _selectedDay
        .map { day -> if (day == null) emptyList() else fakeDoses(day) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun previousMonth() = _month.update { it.minusMonths(1) }

    fun nextMonth() = _month.update { it.plusMonths(1) }

    // Tocar el día abierto lo cierra; tocar otro lo abre
    fun selectDay(date: LocalDate) {
        _selectedDay.update { if (it == date) null else date }
    }

    private val sampleDoses = listOf(
        DoseUi(1, LocalTime.of(8, 0), "Metformina 850 mg", "1 comprimido · desayuno", true),
        DoseUi(2, LocalTime.of(14, 0), "Enalapril 10 mg", "1 comprimido", false),
        DoseUi(3, LocalTime.of(21, 0), "Atorvastatina 20 mg", "1 comprimido · cena", false)
    )

    // Mismo criterio que las rayitas: día % 4 tomas
    private fun fakeDoses(day: LocalDate): List<DoseUi> = sampleDoses.take(day.dayOfMonth % 4)

    private fun fakeCounts(month: YearMonth): Map<LocalDate, Int> =
        (1..month.lengthOfMonth())
            .associate { month.atDay(it) to (it % 4) }
            .filterValues { it > 0 }
}