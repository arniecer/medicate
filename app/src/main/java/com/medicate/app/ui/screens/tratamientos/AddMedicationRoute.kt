package com.medicate.app.ui.screens.tratamientos

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.medicate.app.data.local.database.AppDatabase
import com.medicate.app.data.repository.AppRepositorio
import com.medicate.app.notifications.ExactAlarmPermissionHelper
import com.medicate.app.notifications.MedicationReminderSync
import com.medicate.app.notifications.NotificationPermissionHelper
import com.medicate.app.viewmodel.MedicamentoFormularioViewModel
import com.medicate.app.ui.components.EstadoOperacion
import kotlinx.coroutines.launch

@Composable
fun AddMedicationRoute(perfilId: Long, medicamentoId: Long, tratamientoId: Long, app: AppRepositorio,
    onSaved: (Long) -> Unit, onBack: () -> Unit) {
    val vm: MedicamentoFormularioViewModel = viewModel(key = "formulario-$perfilId-$medicamentoId-$tratamientoId",
        factory = viewModelFactory { initializer { MedicamentoFormularioViewModel(perfilId, medicamentoId, tratamientoId, app) } })
    val estado by vm.estado.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingSavedId by remember { mutableStateOf<Long?>(null) }
    var mostrarAvisoExactas by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        val id = pendingSavedId
        pendingSavedId = null
        if (id != null) {
            scope.launch {
                val exactas = MedicationReminderSync(context, AppDatabase.obtenerInstancia(context))
                    .sincronizarTodasLasAlarmas()
                if (!exactas && !ExactAlarmPermissionHelper.hasExactAlarmPermission(context)) {
                    mostrarAvisoExactas = true
                } else {
                    onSaved(id)
                }
            }
        }
    }

    Column {
        EstadoOperacion(estado.cargando || estado.guardando, estado.error,
            if (estado.inicial == null) vm::cargar else null)
        if (estado.compartido) Text("Este medicamento está compartido: cambiar su nombre afectará a otros perfiles.")
        if (estado.inicial != null) AddMedicationScreen(onSave = { datos ->
            vm.guardar(datos) { id ->
                if (!NotificationPermissionHelper.hasNotificationPermission(context) &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                ) {
                    pendingSavedId = id
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    scope.launch {
                        val exactas = MedicationReminderSync(context, AppDatabase.obtenerInstancia(context))
                            .sincronizarTodasLasAlarmas()
                        if (!exactas && !ExactAlarmPermissionHelper.hasExactAlarmPermission(context)) {
                            pendingSavedId = id
                            mostrarAvisoExactas = true
                        } else {
                            onSaved(id)
                        }
                    }
                }
            }
        },
            initial = estado.inicial!!, editing = medicamentoId != 0L, saving = estado.guardando,
            pautaEditable = estado.pautaEditable)
        else if (!estado.cargando) TextButton(onClick = onBack) { Text("Volver") }
    }

    if (mostrarAvisoExactas) {
        AlertDialog(
            onDismissRequest = {
                mostrarAvisoExactas = false
                pendingSavedId?.let { id ->
                    pendingSavedId = null
                    onSaved(id)
                }
            },
            title = { Text("Alarmas exactas") },
            text = { Text("Para que los recordatorios suenen a la hora exacta, puedes permitir alarmas exactas en los ajustes.") },
            confirmButton = {
                TextButton(onClick = {
                    ExactAlarmPermissionHelper.requestExactAlarmPermission(context)
                    mostrarAvisoExactas = false
                    pendingSavedId?.let { id ->
                        pendingSavedId = null
                        onSaved(id)
                    }
                }) { Text("Abrir ajustes") }
            },
            dismissButton = {
                TextButton(onClick = {
                    mostrarAvisoExactas = false
                    pendingSavedId?.let { id ->
                        pendingSavedId = null
                        onSaved(id)
                    }
                }) { Text("Más tarde") }
            }
        )
    }
}
