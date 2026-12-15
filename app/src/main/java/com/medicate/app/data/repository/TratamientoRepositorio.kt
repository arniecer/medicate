package com.medicate.app.data.repository

import com.medicate.app.data.local.relation.TratamientoConHorarios
import com.medicate.app.data.local.relation.TratamientoConMedicamento
import java.time.LocalDateTime

import androidx.room.withTransaction
import com.medicate.app.data.local.database.AppDatabase
import com.medicate.app.data.local.entity.Horario
import com.medicate.app.data.local.entity.Tratamiento
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeParseException
import kotlinx.coroutines.flow.Flow

class TratamientoRepositorio(private val baseDeDatos: AppDatabase) {
    private val tratamientoDao = baseDeDatos.tratamientoDao()
    private val horarioDao = baseDeDatos.horarioDao()

    suspend fun buscarPorId(perfilId: Long, id: Long): Tratamiento? =
        tratamientoDao.buscarPorIdYPerfil(perfilId, id)

    fun obtenerPorPerfil(perfilId: Long): Flow<List<Tratamiento>> =
        tratamientoDao.obtenerPorPerfil(perfilId)

    fun obtenerActivos(perfilId: Long): Flow<List<Tratamiento>> =
        tratamientoDao.obtenerActivos(perfilId)

    fun obtenerHorarios(perfilId: Long, tratamientoId: Long): Flow<List<Horario>> =
        horarioDao.obtenerPorTratamientoYPerfil(perfilId, tratamientoId)

    suspend fun crearConHorarios(tratamiento: Tratamiento, horarios: List<Horario>): Long {
        require(tratamiento.id == 0L) { "Solo se pueden crear tratamientos nuevos con ID 0" }
        validarTratamiento(tratamiento)
        require(horarios.isNotEmpty()) { "El tratamiento debe tener al menos un horario" }
        horarios.forEach { validarHorario(it) }

        return baseDeDatos.withTransaction {
            require(baseDeDatos.perfilDao().buscarPorId(tratamiento.perfilId) != null) {
                "El perfil no existe"
            }
            require(baseDeDatos.medicamentoDao().buscarPorId(tratamiento.medicamentoId) != null) {
                "El medicamento no existe"
            }
            val idGenerado = tratamientoDao.insertar(tratamiento)
            horarios.forEach { horario ->
                horarioDao.insertar(horario.copy(id = 0, tratamientoId = idGenerado))
            }
            idGenerado
        }
    }

    private fun validarTratamiento(tratamiento: Tratamiento) {
        val inicio = validarFecha(tratamiento.fechaInicio)
        tratamiento.fechaFin?.let { fechaFin ->
            require(!validarFecha(fechaFin).isBefore(inicio)) {
                "La fecha de fin no puede ser anterior a la fecha de inicio"
            }
        }
    }

    private fun validarFecha(fecha: String): LocalDate {
        require(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(fecha)) {
            "La fecha debe tener formato yyyy-MM-dd"
        }
        try {
            return LocalDate.parse(fecha)
        } catch (error: DateTimeParseException) {
            throw IllegalArgumentException("La fecha no es válida: $fecha", error)
        }
    }

    private fun validarHorario(horario: Horario) {
        require(Regex("[0-9]{2}:[0-9]{2}").matches(horario.hora)) {
            "La hora debe tener formato HH:mm"
        }
        try {
            LocalTime.parse(horario.hora)
        } catch (error: DateTimeParseException) {
            throw IllegalArgumentException("La hora no es válida: ${horario.hora}", error)
        }
        require(Regex("[1-7](,[1-7])*").matches(horario.diasSemana)) {
            "Los días deben ser números del 1 al 7 separados por comas"
        }
        val dias = horario.diasSemana.split(",")
        require(dias.size == dias.toSet().size) { "Los días no pueden repetirse" }
        require(horario.cantidadPorToma.isFinite() && horario.cantidadPorToma > 0) {
            "La cantidad por toma debe ser finita y mayor que cero"
        }
        require(horario.unidad.isNotBlank()) { "La unidad no puede estar vacía" }
    }
    fun obtenerConMedicamento(perfilId: Long): Flow<List<TratamientoConMedicamento>> =
        baseDeDatos.tratamientoDao().obtenerConMedicamento(perfilId)
    fun obtenerInactivos(perfilId: Long): Flow<List<Tratamiento>> = tratamientoDao.obtenerInactivos(perfilId)

    fun obtenerHistorial(perfilId: Long): Flow<List<Tratamiento>> = tratamientoDao.obtenerPorPerfil(perfilId)

    fun obtenerConHorarios(perfilId: Long): Flow<List<TratamientoConHorarios>> =
        tratamientoDao.obtenerConHorarios(perfilId)

    // Conserva la identidad del tratamiento para no reinterpretar su historial.
    suspend fun actualizar(perfilId: Long, tratamiento: Tratamiento) = baseDeDatos.withTransaction {
        val anterior = obtenerPropio(perfilId, tratamiento.id)
        require(tratamiento.perfilId == anterior.perfilId && tratamiento.medicamentoId == anterior.medicamentoId) {
            "No se puede cambiar el perfil ni el medicamento de un tratamiento"
        }
        require(tratamiento.activo == anterior.activo) { "Utiliza finalizar para cerrar el tratamiento" }
        validarTratamiento(tratamiento)
        val cambianFechas = tratamiento.fechaInicio != anterior.fechaInicio || tratamiento.fechaFin != anterior.fechaFin
        if (cambianFechas) {
            require(baseDeDatos.tomaDao().contarPorTratamiento(tratamiento.id) == 0) {
                "No se pueden cambiar las fechas de un tratamiento con tomas"
            }
        }
        tratamientoDao.actualizar(tratamiento)
    }

    private suspend fun obtenerPropio(perfilId: Long, id: Long): Tratamiento {
        val tratamiento = requireNotNull(tratamientoDao.buscarPorId(id)) { "El tratamiento no existe" }
        require(tratamiento.perfilId == perfilId) { "El tratamiento no pertenece al perfil" }
        return tratamiento
    }

    // Elimina solo pendientes futuras; el historial y sus horarios permanecen.
    suspend fun finalizar(perfilId: Long, tratamientoId: Long) = baseDeDatos.withTransaction {
        val tratamiento = obtenerPropio(perfilId, tratamientoId)
        if (tratamiento.activo) {
            val ahora = LocalDateTime.now()
            require(!validarFecha(tratamiento.fechaInicio).isAfter(ahora.toLocalDate())) { "El tratamiento todavía no ha empezado" }
            val fin = minOf(tratamiento.fechaFin ?: ahora.toLocalDate().toString(), ahora.toLocalDate().toString())
            tratamientoDao.actualizar(tratamiento.copy(activo = false, fechaFin = fin))
            for (horario in horarioDao.obtenerActivosParaGenerar(tratamientoId)) {
                horarioDao.actualizar(horario.copy(activo = false))
            }
            baseDeDatos.tomaDao().eliminarPendientesFuturas(tratamientoId, ahora.toLocalDate().toString(), ahora.toLocalTime().toString().take(5))
        }
    }
    // Antes de generar tomas es seguro ajustar la pauta sin versionarla.
    suspend fun modificarHorario(perfilId: Long, horario: Horario) = baseDeDatos.withTransaction {
        obtenerPropio(perfilId, horario.tratamientoId)
        val anterior = requireNotNull(horarioDao.buscarPorId(horario.id)) { "El horario no existe" }
        require(anterior.tratamientoId == horario.tratamientoId) { "No se puede mover el horario a otro tratamiento" }
        require(baseDeDatos.tomaDao().contarPorTratamiento(horario.tratamientoId) == 0) {
            "Modificar una pauta con tomas requiere fechas de vigencia; operación no disponible"
        }
        validarHorario(horario)
        horarioDao.actualizar(horario)
    }

    suspend fun agregarHorario(perfilId: Long, horario: Horario): Long = baseDeDatos.withTransaction {
        val tratamiento = obtenerPropio(perfilId, horario.tratamientoId)
        require(tratamiento.activo) { "El tratamiento está inactivo" }
        require(horario.id == 0L) { "El horario debe ser nuevo" }
        require(baseDeDatos.tomaDao().contarPorTratamiento(horario.tratamientoId) == 0) {
            "Añadir una pauta con tomas requiere fechas de vigencia; operación no disponible"
        }
        validarHorario(horario)
        horarioDao.insertar(horario)
    }

    suspend fun desactivarHorario(perfilId: Long, horarioId: Long) = baseDeDatos.withTransaction {
        val horario = requireNotNull(horarioDao.buscarPorId(horarioId)) { "El horario no existe" }
        obtenerPropio(perfilId, horario.tratamientoId)
        horarioDao.actualizar(horario.copy(activo = false))
        val ahora = LocalDateTime.now()
        baseDeDatos.tomaDao().eliminarPendientesDeHorario(horarioId, ahora.toLocalDate().toString(), ahora.toLocalTime().toString().take(5))
        Unit
    }

    // Reemplaza una pauta únicamente antes de generar tomas; nunca borra historial.
    suspend fun reemplazarHorarios(perfilId: Long, tratamientoId: Long, horarios: List<Horario>) = baseDeDatos.withTransaction {
        require(obtenerPropio(perfilId, tratamientoId).activo) { "El tratamiento está finalizado" }
        require(baseDeDatos.tomaDao().contarPorTratamiento(tratamientoId) == 0) { "No se puede cambiar una pauta con tomas" }
        require(horarios.isNotEmpty()) { "Añade al menos un horario" }
        horarios.forEach { validarHorario(it) }
        horarioDao.eliminarPorTratamiento(tratamientoId)
        horarios.forEach { horarioDao.insertar(it.copy(id = 0, tratamientoId = tratamientoId)) }
    }
}
