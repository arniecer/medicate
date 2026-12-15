package com.medicate.app.ui.screens.detallemedicamento

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalUriHandler
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.medicate.app.data.repository.AppRepositorio
import com.medicate.app.viewmodel.DetalleViewModel
import com.medicate.app.ui.components.EstadoOperacion
import com.medicate.app.ui.screens.inicio.numero

@Composable
fun MedicationDetailRoute(perfilId: Long, medicamentoId: Long, app: AppRepositorio,
    onBack: () -> Unit, onEdit: (Long) -> Unit) {
    val vm: DetalleViewModel = viewModel(key = "detalle-$perfilId-$medicamentoId",
        factory = viewModelFactory { initializer { DetalleViewModel(perfilId, medicamentoId, app) } })
    val estado by vm.estado.collectAsStateWithLifecycle()
    var elegir by rememberSaveable { mutableStateOf(false) }
    var mensaje by rememberSaveable { mutableStateOf<String?>(null) }
    val uriHandler = LocalUriHandler.current
    Column {
        EstadoOperacion(estado.cargando, estado.error, vm::cargar)
        val datos = estado.datos
        if (datos == null && !estado.cargando) TextButton(onClick = onBack) { Text("Volver") }
        if (datos != null) {
            val medicamento = datos.medicamento
            MedicationDetailScreen(MedicationDetail(
                name = medicamento.nombre,
                presentation = listOfNotNull(medicamento.principioActivo, medicamento.concentracion, medicamento.formato, medicamento.viaAdministracion).joinToString(" · ").ifBlank { "Sin presentación registrada" },
                profileName = datos.perfil.nombre,
                dose = datos.tratamientos.joinToString("\n") { r ->
                    "Tratamiento ${r.tratamiento.id}: " + r.horarios.joinToString(" · ") { "${numero(it.cantidadPorToma)} ${it.unidad}" }
                }.ifBlank { "Sin tratamiento registrado" },
                times = datos.tratamientos.flatMap { r -> r.horarios.map { "${it.hora} (días ${it.diasSemana})" + if (it.activo) "" else " · Inactivo" } },
                instructions = datos.tratamientos.joinToString("\n\n") { r ->
                    val t = r.tratamiento
                    "Tratamiento ${t.id}: ${t.fechaInicio} — ${t.fechaFin ?: "sin fecha de fin"}" +
                        (if (t.activo) "" else " · Finalizado") + "\n" + t.instrucciones.orEmpty()
                } + datos.renovaciones.joinToString("", prefix = "") { "\nRenovación: ${it.fechaPrevista}" + if (it.completada) " · Completada" else " · Pendiente" },
                remaining = datos.inventario?.cantidadActual ?: 0.0,
                minimum = datos.inventario?.cantidadMinima ?: 0.0,
                unit = datos.inventario?.unidad ?: "unidades",
                hasInventory = datos.inventario != null
            ), onBack = onBack, onEdit = {
                if (datos.tratamientos.size > 1) elegir = true
                else onEdit(datos.tratamientos.singleOrNull()?.tratamiento?.id ?: 0L)
            }, onOpenLeaflet = {
                val url = medicamento.urlProspecto
                if (url.isNullOrBlank()) mensaje = "No hay un prospecto oficial registrado para este medicamento"
                else if (android.net.Uri.parse(url).scheme !in listOf("https", "http")) mensaje = "La dirección del prospecto no es válida"
                else try { uriHandler.openUri(url) } catch (_: Exception) { mensaje = "No se puede abrir el prospecto" }
            })
            if (elegir) AlertDialog(onDismissRequest = { elegir = false }, title = { Text("Seleccionar tratamiento") },
                text = { Column { datos.tratamientos.forEach { r ->
                    TextButton(onClick = { elegir = false; onEdit(r.tratamiento.id) }) {
                        Text("${r.tratamiento.fechaInicio} · ${r.horarios.joinToString { it.hora }}")
                    }
                } } }, confirmButton = { TextButton(onClick = { elegir = false }) { Text("Cancelar") } })
        }
    }
    if (mensaje != null) AlertDialog(onDismissRequest = { mensaje = null }, text = { Text(mensaje.orEmpty()) },
        confirmButton = { TextButton(onClick = { mensaje = null }) { Text("Aceptar") } })
}
