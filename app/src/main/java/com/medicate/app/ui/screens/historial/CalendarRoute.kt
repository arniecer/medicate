package com.medicate.app.ui.screens.historial

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.medicate.app.viewmodel.CalendarioViewModel
import com.medicate.app.data.repository.AppRepositorio
import com.medicate.app.ui.components.EstadoOperacion

@Composable
fun CalendarRoute(profileId: Long, repositorios: AppRepositorio) {
    val vm: CalendarioViewModel = viewModel(key = "calendar_$profileId",
        factory = viewModelFactory { initializer { CalendarioViewModel(profileId, repositorios.tomaRepositorio) } })
    val estado by vm.estado.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.reintentar() }
    Column {
        EstadoOperacion(estado.cargando, estado.error, vm::reintentar)
        CalendarScreen(month = estado.mes, doseCounts = estado.cantidades, selectedDay = estado.dia,
            selectedDoses = estado.tomas, onPreviousMonth = vm::mesAnterior,
            onNextMonth = vm::mesSiguiente, onDayClick = vm::seleccionarDia, loading = estado.cargando)
    }
}
