package com.medicate.app.ui.screens.tratamientos

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.medicate.app.data.repository.AppRepositorio
import com.medicate.app.viewmodel.MedicamentoFormularioViewModel
import com.medicate.app.ui.components.EstadoOperacion

@Composable
fun AddMedicationRoute(perfilId: Long, medicamentoId: Long, tratamientoId: Long, app: AppRepositorio,
    onSaved: (Long) -> Unit, onBack: () -> Unit) {
    val vm: MedicamentoFormularioViewModel = viewModel(key = "formulario-$perfilId-$medicamentoId-$tratamientoId",
        factory = viewModelFactory { initializer { MedicamentoFormularioViewModel(perfilId, medicamentoId, tratamientoId, app) } })
    val estado by vm.estado.collectAsStateWithLifecycle()
    Column {
        EstadoOperacion(estado.cargando || estado.guardando, estado.error,
            if (estado.inicial == null) vm::cargar else null)
        if (estado.compartido) Text("Este medicamento está compartido: cambiar su nombre afectará a otros perfiles.")
        if (estado.inicial != null) AddMedicationScreen(onSave = { vm.guardar(it, onSaved) },
            initial = estado.inicial!!, editing = medicamentoId != 0L, saving = estado.guardando,
            pautaEditable = estado.pautaEditable)
        else if (!estado.cargando) TextButton(onClick = onBack) { Text("Volver") }
    }
}
