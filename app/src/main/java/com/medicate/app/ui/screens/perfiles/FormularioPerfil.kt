package com.medicate.app.ui.screens.perfiles

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medicate.app.data.local.entity.Perfil
import com.medicate.app.ui.components.EstadoOperacion
import com.medicate.app.viewmodel.PerfilesViewModel

@Composable
fun FormularioPerfil(vm: PerfilesViewModel, perfil: Perfil?, alVolver: () -> Unit) {
    var nombre by rememberSaveable(perfil?.id) { mutableStateOf(perfil?.nombre.orEmpty()) }
    var confirmarEliminacion by rememberSaveable(perfil?.id) { mutableStateOf(false) }
    val guardando by vm.guardando.collectAsStateWithLifecycle()
    val error by vm.errorOperacion.collectAsStateWithLifecycle()
    LaunchedEffect(perfil?.id) { vm.limpiarErrorOperacion() }
    BackHandler(enabled = guardando) {}

    Column(
        modifier = Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (perfil == null) "Crear perfil" else "Editar perfil",
                style = MaterialTheme.typography.headlineMedium
            )
            CampoNombrePerfil(nombre, { nombre = it }, guardando)
            EstadoOperacion(guardando, error)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                TextButton(onClick = alVolver, enabled = !guardando) { Text("Cancelar") }
                Button(
                    onClick = { vm.guardar(nombre, perfil, alVolver) },
                    enabled = !guardando && nombre.isNotBlank()
                ) {
                    Text("Guardar")
                }
            }
            if (perfil != null) {
                TextButton(onClick = { confirmarEliminacion = true }, enabled = !guardando) {
                    Text("Eliminar perfil", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    if (perfil != null && confirmarEliminacion) {
        AlertDialog(
            onDismissRequest = { confirmarEliminacion = false },
            title = { Text("¿Eliminar perfil?") },
            text = { Text("Se eliminará el perfil «${perfil.nombre}». Esta acción no se puede deshacer.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarEliminacion = false
                    vm.eliminar(perfil, alVolver)
                }) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmarEliminacion = false }) { Text("Cancelar") } }
        )
    }
}

@Composable
fun DialogoAjustesPerfil(
    vm: PerfilesViewModel,
    perfil: Perfil,
    alCerrar: () -> Unit,
    alCambiarPerfil: () -> Unit
) {
    var nombre by rememberSaveable(perfil.id) { mutableStateOf(perfil.nombre) }
    val guardando by vm.guardando.collectAsStateWithLifecycle()
    val error by vm.errorOperacion.collectAsStateWithLifecycle()
    LaunchedEffect(perfil.id) { vm.limpiarErrorOperacion() }

    AlertDialog(
        onDismissRequest = { if (!guardando) alCerrar() },
        title = { Text("Ajustes del perfil") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CampoNombrePerfil(nombre, { nombre = it }, guardando)
                EstadoOperacion(guardando, error)
                TextButton(onClick = alCambiarPerfil, enabled = !guardando) { Text("Cambiar perfil") }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { vm.guardar(nombre, perfil, alCerrar) },
                enabled = !guardando && nombre.isNotBlank()
            ) {
                Text("Guardar")
            }
        },
        dismissButton = { TextButton(onClick = alCerrar, enabled = !guardando) { Text("Cancelar") } }
    )
}

@Composable
private fun CampoNombrePerfil(nombre: String, alCambiar: (String) -> Unit, guardando: Boolean) {
    OutlinedTextField(
        value = nombre,
        onValueChange = alCambiar,
        modifier = Modifier.fillMaxWidth(),
        label = { Text("Nombre") },
        enabled = !guardando
    )
}
