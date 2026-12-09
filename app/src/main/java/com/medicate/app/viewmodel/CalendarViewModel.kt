package com.medicate.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import java.time.LocalDate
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

    // Número de tomas por día del mes visible.
    // TEMPORAL: datos de prueba. Se sustituirá por una consulta de Room por rango de fechas.
    val doseCounts: StateFlow<Map<LocalDate, Int>> = _month
        .map { fakeCounts(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun previousMonth() = _month.update { it.minusMonths(1) }

    fun nextMonth() = _month.update { it.plusMonths(1) }

    private fun fakeCounts(month: YearMonth): Map<LocalDate, Int> =
        (1..month.lengthOfMonth())
            .associate { month.atDay(it) to (it % 4) }
            .filterValues { it > 0 }
}