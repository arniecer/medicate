package com.medicate.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medicate.app.data.repository.TomaRepositorio
import com.medicate.app.ui.screens.inicio.DoseUi
import com.medicate.app.ui.screens.inicio.aUi
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EstadoCalendario(
    val mes: YearMonth = YearMonth.now(),
    val cantidades: Map<LocalDate, Int> = emptyMap(),
    val cargando: Boolean = true,
    val error: String? = null,
    // Día abierto debajo del calendario (null = ninguno)
    val dia: LocalDate? = LocalDate.now(),
    val tomas: List<DoseUi> = emptyList()
)

class CalendarioViewModel(private val perfilId: Long, private val tomas: TomaRepositorio) : ViewModel() {
    private val estadoMutable = MutableStateFlow(EstadoCalendario())
    val estado = estadoMutable.asStateFlow()
    private var consulta: Job? = null
    private var porDia = emptyMap<LocalDate, List<DoseUi>>()

    init { cargarMes(estadoMutable.value.mes) }
    fun mesAnterior() = cargarMes(estadoMutable.value.mes.minusMonths(1))
    fun mesSiguiente() = cargarMes(estadoMutable.value.mes.plusMonths(1))
    fun reintentar() = cargarMes(estadoMutable.value.mes)

    // Tocar el día abierto lo cierra; tocar otro lo abre
    fun seleccionarDia(fecha: LocalDate) {
        val dia = fecha.takeUnless { it == estado.value.dia }
        estadoMutable.update { it.copy(dia = dia, tomas = porDia[dia].orEmpty()) }
    }

    private fun cargarMes(mes: YearMonth) {
        consulta?.cancel()
        porDia = emptyMap()
        estadoMutable.update { it.copy(mes = mes, cantidades = emptyMap(), tomas = emptyList(), cargando = true,
            error = null, dia = it.dia?.takeIf { fecha -> YearMonth.from(fecha) == mes }) }
        consulta = viewModelScope.launch {
            try {
                val desde = mes.atDay(1).toString()
                val hasta = mes.atEndOfMonth().toString()
                tomas.generarParaPeriodo(perfilId, desde, hasta)
                tomas.obtenerConMedicamento(perfilId).collect { lista ->
                    porDia = lista.filter { it.toma.fechaProgramada in desde..hasta }
                        .sortedBy { it.toma.horaProgramada }
                        .groupBy { LocalDate.parse(it.toma.fechaProgramada) }
                        .mapValues { (_, registros) -> registros.map { it.aUi() } }
                    estadoMutable.update { it.copy(cantidades = porDia.mapValues { (_, lista) -> lista.size },
                        tomas = porDia[it.dia].orEmpty(), cargando = false) }
                }
            } catch (cancelacion: CancellationException) {
                throw cancelacion
            } catch (error: Exception) {
                estadoMutable.update { it.copy(cargando = false, error = error.message ?: "No se puede cargar el calendario") }
            }
        }
    }
}
