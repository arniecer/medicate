package com.medicate.app.ui.screens.renovaciones

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.ui.platform.LocalContext
import com.medicate.app.data.local.database.AppDatabase
import com.medicate.app.notifications.MedicationReminderSync
import com.medicate.app.data.repository.AppRepositorio
import com.medicate.app.viewmodel.AvisosViewModel
import com.medicate.app.viewmodel.InventarioViewModel
import com.medicate.app.ui.components.EstadoOperacion
import com.medicate.app.ui.screens.inventario.ReposicionDialog

@Composable
fun RenewalsRoute(perfilId: Long, app: AppRepositorio) {
    val vm: AvisosViewModel = viewModel(key = "avisos-$perfilId",
        factory = viewModelFactory { initializer { AvisosViewModel(perfilId, app) } })
    val inventario: InventarioViewModel = viewModel(key = "stock-avisos-$perfilId",
        factory = viewModelFactory { initializer { InventarioViewModel(perfilId, app) } })
    val estado by vm.estado.collectAsStateWithLifecycle()
    val stock by inventario.estado.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var reponer by rememberSaveable { mutableStateOf<Long?>(null) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.cargar() }
    Column {
        EstadoOperacion(estado.cargando, estado.error, vm::cargar)
        RenewalsScreen(estado.avisos, onResolve = { aviso ->
            if (aviso.type == NoticeType.RENEWAL) {
                vm.completar(aviso.id)
                MedicationReminderSync(context, AppDatabase.obtenerInstancia(context)).cancelarRenovacion(aviso.id)
            } else reponer = aviso.medicamentoId
        }, saving = estado.guardando, loading = estado.cargando)
    }
    if (reponer != null) ReposicionDialog(stock.items, reponer, stock.guardando, stock.error,
        onDismiss = { if (!stock.guardando) reponer = null },
        onSave = { id, cantidad -> inventario.reponer(id, cantidad) { reponer = null } })
}
