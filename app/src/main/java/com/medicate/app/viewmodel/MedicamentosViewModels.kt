package com.medicate.app.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medicate.app.data.local.entity.*
import com.medicate.app.data.local.relation.TratamientoConMedicamento
import com.medicate.app.data.repository.AppRepositorio
import com.medicate.app.ui.screens.inicio.numero
import com.medicate.app.ui.screens.inventario.InventoryItem
import com.medicate.app.ui.screens.renovaciones.*
import com.medicate.app.ui.screens.tratamientos.NewMedication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class EstadoInventario(val items: List<InventoryItem> = emptyList(), val cargando: Boolean = true,
    val guardando: Boolean = false, val error: String? = null)

class InventarioViewModel(private val perfilId: Long, private val app: AppRepositorio) : ViewModel() {
    private val mutable = MutableStateFlow(EstadoInventario())
    val estado = mutable.asStateFlow()
    private var consulta: Job? = null
    init { cargar() }
    fun cargar() {
        consulta?.cancel()
        mutable.update { it.copy(cargando = true, error = null) }
        consulta = viewModelScope.launch {
            try {
                app.inventarioRepositorio.obtenerConMedicamento(perfilId).collect { lista ->
                    mutable.update { it.copy(cargando = false, items = lista.map { r ->
                        val i = r.inventario
                        InventoryItem(i.medicamentoId, r.nombreMedicamento, i.cantidadActual, i.cantidadMinima,
                            maxOf(i.cantidadActual, i.cantidadMinima * 2, 1.0), i.unidad)
                    }) }
                }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.update { it.copy(cargando = false, error = e.message ?: "No se puede cargar el inventario") } }
        }
    }
    fun reponer(medicamentoId: Long, texto: String, terminado: () -> Unit) {
        if (estado.value.guardando) return
        mutable.update { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            try {
                val cantidad = requireNotNull(texto.replace(',', '.').toDoubleOrNull()) { "Introduce una cantidad válida" }
                app.inventarioRepositorio.incrementarCantidad(perfilId, medicamentoId, cantidad)
                terminado()
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.update { it.copy(error = e.message ?: "No se pudo reponer") } }
            finally { mutable.update { it.copy(guardando = false) } }
        }
    }
}

data class EstadoAvisos(val avisos: List<NoticeItem> = emptyList(), val cargando: Boolean = true,
    val guardando: Boolean = false, val error: String? = null)

class AvisosViewModel(private val perfilId: Long, private val app: AppRepositorio) : ViewModel() {
    private val mutable = MutableStateFlow(EstadoAvisos())
    val estado = mutable.asStateFlow()
    private var consulta: Job? = null
    init { cargar() }
    fun cargar() {
        consulta?.cancel()
        mutable.update { it.copy(cargando = true, error = null) }
        consulta = viewModelScope.launch {
            try {
                combine(app.renovacionRepositorio.obtenerConMedicamento(perfilId),
                    app.inventarioRepositorio.obtenerConMedicamento(perfilId)) { renovaciones, inventario ->
                    val hoy = LocalDate.now()
                    renovaciones.sortedBy { it.renovacion.fechaPrevista }.map { r ->
                        val v = r.renovacion
                        NoticeItem(v.id, NoticeType.RENEWAL, r.nombreMedicamento,
                            "Receta hasta ${v.fechaPrevista}" + (v.notas?.let { " · $it" } ?: ""),
                            ChronoUnit.DAYS.between(hoy, LocalDate.parse(v.fechaPrevista)).toInt(), v.completada, diasAntelacion = v.diasAntelacion)
                    } + inventario.filter { it.inventario.cantidadActual <= it.inventario.cantidadMinima }.map { r ->
                        val i = r.inventario
                        NoticeItem(i.id, NoticeType.LOW_STOCK, r.nombreMedicamento,
                            "Quedan ${numero(i.cantidadActual)} ${i.unidad} · mínimo ${numero(i.cantidadMinima)}",
                            null, false, i.medicamentoId)
                    }
                }.collect { lista -> mutable.update { it.copy(avisos = lista, cargando = false) } }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.update { it.copy(cargando = false, error = e.message ?: "No se pueden cargar los avisos") } }
        }
    }
    fun completar(id: Long) {
        if (estado.value.guardando) return
        mutable.update { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            try { app.renovacionRepositorio.marcarComoCompletada(perfilId, id) }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.update { it.copy(error = e.message ?: "No se pudo completar") } }
            finally { mutable.update { it.copy(guardando = false) } }
        }
    }
}

data class DatosDetalle(val medicamento: Medicamento, val perfil: Perfil,
    val tratamientos: List<TratamientoConMedicamento>, val inventario: Inventario?, val renovaciones: List<Renovacion>)
data class EstadoDetalle(val datos: DatosDetalle? = null, val cargando: Boolean = true, val error: String? = null)

class DetalleViewModel(private val perfilId: Long, private val medicamentoId: Long, private val app: AppRepositorio) : ViewModel() {
    private val mutable = MutableStateFlow(EstadoDetalle())
    val estado = mutable.asStateFlow()
    private var consulta: Job? = null
    init { cargar() }
    fun cargar() {
        consulta?.cancel()
        mutable.update { it.copy(cargando = true, error = null) }
        consulta = viewModelScope.launch {
            try {
                combine(app.medicamentoRepositorio.observarPorPerfil(perfilId, medicamentoId),
                    app.perfilRepositorio.obtenerTodos(), app.tratamientoRepositorio.obtenerConMedicamento(perfilId),
                    app.inventarioRepositorio.obtenerPorPerfil(perfilId), app.renovacionRepositorio.obtenerPorPerfil(perfilId)
                ) { medicamento, perfiles, tratamientos, inventario, renovaciones ->
                    val propios = tratamientos.filter { it.tratamiento.medicamentoId == medicamentoId }
                    DatosDetalle(requireNotNull(medicamento) { "El medicamento no pertenece al perfil o ya no existe" },
                        requireNotNull(perfiles.find { it.id == perfilId }) { "El perfil no existe" }, propios,
                        inventario.find { it.medicamentoId == medicamentoId }, renovaciones.filter { r -> propios.any { it.tratamiento.id == r.tratamientoId } })
                }.collect { datos -> mutable.value = EstadoDetalle(datos, false) }
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.value = EstadoDetalle(cargando = false, error = e.message ?: "No se puede cargar el detalle") }
        }
    }
}

data class EstadoFormulario(val inicial: NewMedication? = null, val cargando: Boolean = true,
    val guardando: Boolean = false, val error: String? = null, val pautaEditable: Boolean = true, val compartido: Boolean = false)

class MedicamentoFormularioViewModel(private val perfilId: Long, private val medicamentoId: Long,
    private val tratamientoId: Long, private val app: AppRepositorio) : ViewModel() {
    private val mutable = MutableStateFlow(EstadoFormulario())
    val estado = mutable.asStateFlow()
    private var medicamento = Medicamento(nombre = "")
    private var stockAnterior: Double? = null
    private var unidadAnterior: String? = null
    init { cargar() }
    fun cargar() {
        mutable.update { it.copy(cargando = true, error = null) }
        viewModelScope.launch {
            try {
                requireNotNull(app.perfilRepositorio.buscarPorId(perfilId)) { "El perfil no existe" }
                if (medicamentoId == 0L) {
                    mutable.value = EstadoFormulario(NewMedication("", "", "", emptyList(), emptySet(), null, false), false)
                    return@launch
                }
                medicamento = requireNotNull(app.medicamentoRepositorio.observarPorPerfil(perfilId, medicamentoId).first()) { "El medicamento no pertenece al perfil" }
                val inventario = app.inventarioRepositorio.buscarPorPerfilYMedicamento(perfilId, medicamentoId)
                stockAnterior = inventario?.cantidadActual
                unidadAnterior = inventario?.unidad
                val tratamiento = if (tratamientoId != 0L) requireNotNull(app.tratamientoRepositorio.buscarPorId(perfilId, tratamientoId)) else null
                require(tratamiento == null || tratamiento.medicamentoId == medicamentoId) { "El tratamiento no corresponde al medicamento" }
                val todosHorarios = if (tratamiento != null) app.tratamientoRepositorio.obtenerHorarios(perfilId, tratamiento.id).first() else emptyList()
                val horarios = todosHorarios.filter { it.activo }.ifEmpty { todosHorarios }
                val primero = horarios.firstOrNull()
                val renovaciones = if (tratamiento != null) app.renovacionRepositorio.obtenerPorTratamiento(perfilId, tratamiento.id).first().filter { !it.completada } else emptyList()
                require(renovaciones.size <= 1) { "Resuelve las renovaciones pendientes antes de editar" }
                val renovacion = renovaciones.singleOrNull()
                val ids = todosHorarios.map { it.id }.toSet()
                val tieneTomas = app.tomaRepositorio.obtenerPorPerfil(perfilId).first().any { it.horarioId in ids }
                val uniforme = horarios.map { Triple(it.cantidadPorToma, it.unidad, it.diasSemana) }.distinct().size <= 1
                val compartido = app.perfilRepositorio.obtenerTodos().first().any { perfil ->
                    perfil.id != perfilId && app.medicamentoRepositorio.observarPorPerfil(perfil.id, medicamentoId).first() != null
                }
                mutable.value = EstadoFormulario(NewMedication(medicamento.nombre,
                    primero?.let { "${numero(it.cantidadPorToma)} ${it.unidad}" + (medicamento.concentracion?.let { c -> " ($c)" } ?: "") } ?: "1 ${inventario?.unidad ?: "unidad"}",
                    numero(inventario?.cantidadActual ?: 0.0), horarios.map { it.hora },
                    primero?.diasSemana?.split(",")?.map { it.toInt() }?.toSet().orEmpty(),
                    renovacion?.fechaPrevista, (renovacion?.diasAntelacion ?: 0) > 0,
                    numero(inventario?.cantidadMinima ?: 0.0), tratamiento?.instrucciones.orEmpty()),
                    cargando = false, pautaEditable = !tieneTomas && uniforme && tratamiento?.activo != false, compartido = compartido)
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.update { it.copy(cargando = false, error = e.message ?: "No se puede cargar el formulario") } }
        }
    }
    fun guardar(datos: NewMedication, terminado: (Long) -> Unit) {
        if (estado.value.guardando) return
        mutable.update { it.copy(guardando = true, error = null) }
        viewModelScope.launch {
            try {
                val dosis = interpretarDosis(datos.dose)
                val cantidad = requireNotNull(datos.quantity.replace(',', '.').toDoubleOrNull()) { "La cantidad debe ser un número" }
                val minimo = requireNotNull(datos.minimum.replace(',', '.').toDoubleOrNull()) { "El mínimo debe ser un número" }
                val unidad = if (!estado.value.pautaEditable) unidadAnterior ?: dosis.second else dosis.second
                val id = app.guardarMedicamento(perfilId, medicamento.copy(nombre = datos.name,
                    concentracion = if (estado.value.pautaEditable) dosis.third else medicamento.concentracion),
                    cantidad, minimo, dosis.first, unidad, datos.times, datos.days,
                    datos.prescriptionUntil, datos.renewalReminder, datos.instructions.ifBlank { null },
                    tratamientoId.takeIf { it != 0L }, stockAnterior, conservarPauta = !estado.value.pautaEditable)
                terminado(id)
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) { mutable.update { it.copy(error = e.message ?: "No se pudo guardar") } }
            finally { mutable.update { it.copy(guardando = false) } }
        }
    }
}

// Solo se interpretan cantidades expresas; nunca se deduce una pauta médica.
fun interpretarDosis(texto: String): Triple<Double, String, String?> {
    val partes = requireNotNull(Regex("^([0-9]+(?:[.,][0-9]+)?) +([\\p{L}]+)(?: *\\(([^()]+)\\))?$").matchEntire(texto.trim())) {
        "Dosis no válida. Ejemplo de formato: 1 comprimido (10 mg)"
    }
    val cantidad = partes.groupValues[1].replace(',', '.').toDouble()
    require(cantidad.isFinite() && cantidad > 0) { "La dosis debe ser positiva" }
    val unidad = when (val u = partes.groupValues[2].lowercase()) {
        "comprimidos" -> "comprimido"; "cápsulas" -> "cápsula"; "capsula", "capsulas" -> "cápsula"
        "unidades" -> "unidad"; "gotas" -> "gota"; else -> u
    }
    return Triple(cantidad, unidad, partes.groupValues[3].ifBlank { null })
}
