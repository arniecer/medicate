package com.medicate.app.viewmodel

import androidx.lifecycle.ViewModel
import com.medicate.app.ui.screens.inicio.DoseUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.LocalTime

class HomeViewModel(private val profielId: Long) : ViewModel() {

    private val _day = MutableStateFlow(LocalDate.now())
    val day: StateFlow<LocalDate> = _day.asStateFlow()

    private val _doses = MutableStateFlow(
        listOf(
            DoseUi(1, LocalTime.of(8, 0), "Metformina 850 mg", "1 comprimido · desayuno", true),
            DoseUi(2, LocalTime.of(14, 0), "Enalapril 10 mg", "1 comprimido", false),
            DoseUi(3, LocalTime.of(21, 0), "Atorvastatina 20 mg", "1 comprimido · cena", false)
        )
    )
    val doses: StateFlow<List<DoseUi>> = _doses.asStateFlow()

    fun selectDay(date: LocalDate){
        _day.value = date
    }

    fun toggleDose(doseId: Long){
        _doses.update { list ->
            list.map { if (it.id == doseId) it.copy(taken = !it.taken) else it }
        }
    }
}