package com.medicate.app.ui.screens.inicio

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.medicate.app.viewmodel.InicioViewModel
import com.medicate.app.data.repository.AppRepositorio
import com.medicate.app.ui.components.EstadoOperacion

@Composable
fun HomeRoute(profileId: Long, repositorios: AppRepositorio, onSettings: () -> Unit) {
    val vm: InicioViewModel = viewModel(key = "home-$profileId",
        factory = viewModelFactory { initializer {
            InicioViewModel(profileId, repositorios.perfilRepositorio, repositorios.tomaRepositorio)
        } })
    val estado by vm.estado.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.seleccionarDia(estado.fecha) }
    Column {
        EstadoOperacion(estado.cargando, estado.mensaje) { vm.seleccionarDia(estado.fecha) }
        HomeScreen(
            profileName = estado.nombrePerfil, // Temporal: vendrá de Room. Ahora observado desde el repositorio.
            selectedDay = estado.fecha,
            doses = estado.tomas,
            onDayChange = vm::seleccionarDia,
            onToggleDose = vm::registrarToma,
            onSettings = onSettings,
            loading = estado.cargando,
            saving = estado.guardando
        )
    }
}
