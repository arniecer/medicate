package com.medicate.app.data.repository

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

    suspend fun buscarPorId(id: Long): Tratamiento? = tratamientoDao.buscarPorId(id)

    fun obtenerPorPerfil(perfilId: Long): Flow<List<Tratamiento>> =
        tratamientoDao.obtenerPorPerfil(perfilId)

    fun obtenerActivos(perfilId: Long): Flow<List<Tratamiento>> =
        tratamientoDao.obtenerActivos(perfilId)

    fun obtenerHorarios(tratamientoId: Long): Flow<List<Horario>> =
        horarioDao.obtenerPorTratamiento(tratamientoId)

    suspend fun crearConHorarios(tratamiento: Tratamiento, horarios: List<Horario>): Long {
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
        require(tratamiento.id == 0L) { "Solo se pueden crear tratamientos nuevos con ID 0" }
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
}
