package com.medicate.app.ui.screens.perfiles

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medicate.app.viewmodel.PerfilesViewModel
import com.medicate.app.data.local.entity.Perfil
import com.medicate.app.ui.components.EstadoOperacion

@Composable
fun PerfilesScreen(vm: PerfilesViewModel, onSelect: (Long) -> Unit) {
    val perfiles by vm.perfiles.collectAsStateWithLifecycle()
    val cargando by vm.cargando.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var crear by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Perfiles", style = MaterialTheme.typography.headlineMedium)
        EstadoOperacion(cargando, error)
        perfiles.forEach { perfil -> Button(onClick = { onSelect(perfil.id) }, modifier = Modifier.fillMaxWidth()) { Text(perfil.nombre) } }
        if (!cargando && perfiles.isEmpty()) Text("No hay perfiles. Crea uno para empezar.")
        OutlinedButton(onClick = { crear = true }) { Text("Crear perfil") }
    }
    if (crear) PerfilDialog(vm, null, { crear = false })
}

@Composable
fun PerfilDialog(vm: PerfilesViewModel, perfil: Perfil?, onDismiss: () -> Unit, onChange: (() -> Unit)? = null) {
    var nombre by rememberSaveable(perfil?.id) { mutableStateOf(perfil?.nombre.orEmpty()) }
    val guardando by vm.guardando.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    AlertDialog(onDismissRequest = { if (!guardando) onDismiss() }, title = { Text(if (perfil == null) "Crear perfil" else "Ajustes del perfil") },
        text = { Column {
            OutlinedTextField(value = nombre, onValueChange = { nombre = it }, label = { Text("Nombre") }, enabled = !guardando)
            EstadoOperacion(guardando, error)
            if (onChange != null) TextButton(onClick = onChange, enabled = !guardando) { Text("Cambiar perfil") }
        } }, confirmButton = { TextButton(onClick = { vm.guardar(nombre, perfil, onDismiss) }, enabled = !guardando && nombre.isNotBlank()) { Text("Guardar") } },
        dismissButton = { TextButton(onClick = onDismiss, enabled = !guardando) { Text("Cancelar") } })
}
