package com.medicate.app.ui.screens.inventario

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.medicate.app.data.repository.AppRepositorio
import com.medicate.app.viewmodel.InventarioViewModel
import com.medicate.app.ui.components.EstadoOperacion

@Composable
fun InventoryRoute(perfilId: Long, app: AppRepositorio, onDetail: (Long) -> Unit, onAdd: () -> Unit) {
    val vm: InventarioViewModel = viewModel(key = "inventario-$perfilId",
        factory = viewModelFactory { initializer { InventarioViewModel(perfilId, app) } })
    val estado by vm.estado.collectAsStateWithLifecycle()
    var reponer by rememberSaveable { mutableStateOf(false) }
    Column {
        EstadoOperacion(estado.cargando, estado.error, vm::cargar)
        InventoryScreen(estado.items, onDetail, { reponer = true }, onAdd, estado.cargando)
    }
    if (reponer) ReposicionDialog(estado.items, null, estado.guardando, estado.error,
        onDismiss = { if (!estado.guardando) reponer = false },
        onSave = { id, cantidad -> vm.reponer(id, cantidad) { reponer = false } })
}

@Composable
fun ReposicionDialog(items: List<InventoryItem>, inicial: Long?, guardando: Boolean, error: String?,
    onDismiss: () -> Unit, onSave: (Long, String) -> Unit) {
    var seleccionado by rememberSaveable { mutableStateOf(inicial) }
    var cantidad by rememberSaveable { mutableStateOf("") }
    var desplegado by remember { mutableStateOf(false) }
    val item = items.find { it.id == seleccionado }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Registrar reposición") }, text = {
        Column {
            OutlinedButton(onClick = { desplegado = true }, enabled = !guardando) { Text(item?.name ?: "Seleccionar medicamento") }
            DropdownMenu(expanded = desplegado, onDismissRequest = { desplegado = false }) {
                items.forEach { opcion -> DropdownMenuItem(text = { Text(opcion.name) },
                    onClick = { seleccionado = opcion.id; desplegado = false }) }
            }
            if (items.isEmpty()) Text("Añade primero un medicamento al inventario")
            OutlinedTextField(value = cantidad, onValueChange = { cantidad = it }, singleLine = true,
                enabled = !guardando, label = { Text("Cantidad a añadir (${item?.unit ?: "unidades"})") })
            EstadoOperacion(guardando, error)
        }
    }, confirmButton = {
        TextButton(enabled = item != null && !guardando && cantidad.isNotBlank(),
            onClick = { seleccionado?.let { onSave(it, cantidad) } }) { Text("Guardar") }
    }, dismissButton = { TextButton(onClick = onDismiss, enabled = !guardando) { Text("Cancelar") } })
}
