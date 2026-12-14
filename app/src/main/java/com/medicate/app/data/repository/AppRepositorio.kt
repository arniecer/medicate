package com.medicate.app.data.repository

import com.medicate.app.data.local.database.AppDatabase
import androidx.room.withTransaction
import com.medicate.app.data.local.entity.*
import java.time.LocalDate
import kotlinx.coroutines.flow.first

class AppRepositorio(private val baseDeDatos: AppDatabase) {
    val perfilRepositorio = PerfilRepositorio(baseDeDatos.perfilDao())
    val medicamentoRepositorio = MedicamentoRepositorio(baseDeDatos.medicamentoDao())
    val tratamientoRepositorio = TratamientoRepositorio(baseDeDatos)
    val tomaRepositorio = TomaRepositorio(baseDeDatos)
    val inventarioRepositorio = InventarioRepositorio(baseDeDatos)
    val renovacionRepositorio = RenovacionRepositorio(baseDeDatos)

    // El alta completa se confirma junta: un fallo no deja registros huérfanos.
    suspend fun guardarMedicamento(
        perfilId: Long, medicamento: Medicamento, cantidad: Double, minimo: Double,
        cantidadPorToma: Double, unidad: String, horas: List<String>, dias: Set<Int>,
        fechaRenovacion: String?, avisar: Boolean, instrucciones: String?,
        tratamientoId: Long? = null, cantidadAnterior: Double? = null, conservarPauta: Boolean = false
    ): Long = baseDeDatos.withTransaction {
        require(baseDeDatos.perfilDao().buscarPorId(perfilId) != null) { "El perfil no existe" }
        require(horas.isNotEmpty() && horas.distinct().size == horas.size) { "Añade al menos un horario, sin repetir horas" }
        require(dias.isNotEmpty()) { "Selecciona al menos un día" }
        require(cantidad.isFinite() && cantidad >= 0 && minimo.isFinite() && minimo >= 0) { "El stock y el mínimo deben ser números no negativos" }
        require(cantidadPorToma.isFinite() && cantidadPorToma > 0 && unidad.isNotBlank()) { "La dosis debe tener cantidad positiva y unidad" }
        val existente = if (medicamento.id != 0L) {
            requireNotNull(medicamentoRepositorio.observarPorPerfil(perfilId, medicamento.id).first()) { "El medicamento no pertenece al perfil" }
        } else null
        val anterior = tratamientoId?.let {
            requireNotNull(tratamientoRepositorio.buscarPorId(perfilId, it)) { "El tratamiento no pertenece al perfil" }
        }
        require(anterior == null || anterior.medicamentoId == medicamento.id) { "El tratamiento no corresponde al medicamento" }
        val id = if (existente == null) medicamentoRepositorio.insertar(medicamento)
            else { medicamentoRepositorio.actualizar(medicamento); medicamento.id }
        val inventario = inventarioRepositorio.buscarPorPerfilYMedicamento(perfilId, id)
        if (inventario == null) {
            inventarioRepositorio.insertar(Inventario(perfilId = perfilId, medicamentoId = id,
                cantidadActual = cantidad, cantidadMinima = minimo, unidad = unidad))
        } else {
            require(inventario.unidad == unidad.trim()) { "No se puede cambiar la unidad del inventario existente" }
            // Si el formulario no cambió el stock, conserva los descuentos concurrentes.
            if (cantidadAnterior == null || cantidad != cantidadAnterior) {
                require(cantidadAnterior == null || inventario.cantidadActual == cantidadAnterior) { "El stock ha cambiado. Vuelve a abrir el formulario" }
                inventarioRepositorio.actualizarCantidad(perfilId, id, cantidad)
            }
            inventarioRepositorio.actualizarCantidadMinima(perfilId, id, minimo)
        }
        val horarios = horas.sorted().map { Horario(tratamientoId = anterior?.id ?: 0,
            hora = it, diasSemana = dias.sorted().joinToString(","), cantidadPorToma = cantidadPorToma, unidad = unidad.trim()) }
        val idTratamiento = if (anterior == null) {
            tratamientoRepositorio.crearConHorarios(Tratamiento(perfilId = perfilId, medicamentoId = id,
                fechaInicio = LocalDate.now().toString(), instrucciones = instrucciones), horarios)
        } else {
            val previos = tratamientoRepositorio.obtenerHorarios(perfilId, anterior.id).first().filter { it.activo }
            val mismos = previos.map { listOf(it.hora, it.diasSemana, it.cantidadPorToma, it.unidad) }.toSet() ==
                horarios.map { listOf(it.hora, it.diasSemana, it.cantidadPorToma, it.unidad) }.toSet()
            if (!mismos && !conservarPauta) {
                require(baseDeDatos.tomaDao().contarPorTratamiento(anterior.id) == 0) { "No se puede cambiar una pauta con tomas. Se conserva el historial" }
                require(anterior.activo) { "El tratamiento está finalizado" }
                // Validar antes de reemplazar: el repositorio conserva sus reglas habituales.
                tratamientoRepositorio.reemplazarHorarios(perfilId, anterior.id, horarios)
            }
            tratamientoRepositorio.actualizar(perfilId, anterior.copy(instrucciones = instrucciones))
            anterior.id
        }
        val pendientes = renovacionRepositorio.obtenerPorTratamiento(perfilId, idTratamiento).first().filter { !it.completada }
        require(pendientes.size <= 1) { "Hay varias renovaciones pendientes; resuélvelas en Avisos antes de editar" }
        val pendiente = pendientes.singleOrNull()
        if (fechaRenovacion != null) {
            val nueva = Renovacion(id = pendiente?.id ?: 0, tratamientoId = idTratamiento,
                fechaPrevista = fechaRenovacion, diasAntelacion = if (avisar) 3 else 0, notas = pendiente?.notas)
            if (pendiente == null) renovacionRepositorio.insertar(perfilId, nueva)
            else renovacionRepositorio.actualizar(perfilId, nueva)
        } else {
            require(!avisar) { "Selecciona la fecha de renovación" }
            pendiente?.let { renovacionRepositorio.eliminar(perfilId, it.id) }
        }
        id
    }

}
