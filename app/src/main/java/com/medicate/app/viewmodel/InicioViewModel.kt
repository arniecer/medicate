package com.medicate.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medicate.app.data.repository.PerfilRepositorio
import com.medicate.app.data.repository.TomaRepositorio
import com.medicate.app.ui.screens.inicio.TomaUi
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.combine
import com.medicate.app.ui.screens.inicio.aUi
import kotlinx.coroutines.launch

data class EstadoInicio(
    val fecha: LocalDate = LocalDate.now(),
    val nombrePerfil: String = "",
    val tomas: List<TomaUi> = emptyList(),
    val cargando: Boolean = true,
    val guardando: Boolean = false,
    val mensaje: String? = null
)

class InicioViewModel(
    private val perfilId: Long,
    private val perfiles: PerfilRepositorio,
    private val tomas: TomaRepositorio,
    fechaInicial: LocalDate = LocalDate.now()
) : ViewModel() {
    private val estadoMutable = MutableStateFlow(EstadoInicio(fecha = fechaInicial))
    val estado = estadoMutable.asStateFlow()
    private var consulta: Job? = null

    init { seleccionarDia(fechaInicial) }

    fun seleccionarDia(fecha: LocalDate) {
        consulta?.cancel()
        estadoMutable.update { it.copy(fecha = fecha, tomas = emptyList(), cargando = true, mensaje = null) }
        consulta = viewModelScope.launch {
            try {
                tomas.generarParaPeriodo(perfilId, fecha.toString(), fecha.toString())
                combine(perfiles.obtenerTodos(), tomas.obtenerDelDiaConMedicamento(perfilId, fecha.toString())) { perfiles, lista ->
                    val perfil = requireNotNull(perfiles.find { it.id == perfilId }) { "El perfil no existe" }
                    perfil.nombre to lista.map { it.aUi() }
                }.collect { (nombre, resultados) ->
                    estadoMutable.update { it.copy(nombrePerfil = nombre, tomas = resultados, cargando = false) }
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (error: Exception) {
                estadoMutable.update { it.copy(cargando = false, mensaje = error.message ?: "No se pueden cargar las tomas") }
            }
        }
    }

    // La casilla solo confirma una toma pendiente; no deshace registros anteriores.
    fun registrarToma(tomaId: Long) {
        if (estadoMutable.value.guardando || estadoMutable.value.tomas.none { it.id == tomaId && it.estado == "pendiente" }) return
        estadoMutable.update { it.copy(guardando = true, mensaje = null) }
        viewModelScope.launch {
            try {
                val resultado = tomas.registrarToma(perfilId, tomaId, LocalDate.now().toString(),
                    LocalTime.now().truncatedTo(ChronoUnit.MINUTES).toString())
                if (resultado.discrepancia != null) {
                    estadoMutable.update { it.copy(mensaje = "Toma registrada. Revisa el inventario: ${resultado.discrepancia}") }
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (error: Exception) {
                estadoMutable.update { it.copy(mensaje = error.message ?: "No se puede registrar la toma") }
            } finally {
                estadoMutable.update { it.copy(guardando = false) }
            }
        }
    }
}
