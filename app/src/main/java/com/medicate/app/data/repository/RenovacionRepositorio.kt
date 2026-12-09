package com.medicate.app.data.repository

import com.medicate.app.data.local.relation.RenovacionConMedicamento
import java.time.format.DateTimeParseException

import androidx.room.withTransaction
import com.medicate.app.data.local.database.AppDatabase
import com.medicate.app.data.local.entity.Renovacion
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RenovacionRepositorio(private val baseDeDatos: AppDatabase) {
    private val dao = baseDeDatos.renovacionDao()

    private fun fecha(valor: String): LocalDate {
        require(Regex("[0-9]{4}-[0-9]{2}-[0-9]{2}").matches(valor)) { "Formato de fecha incorrecto" }
        try {
            return LocalDate.parse(valor)
        } catch (error: DateTimeParseException) {
            throw IllegalArgumentException("La fecha no es válida", error)
        }
    }

    private suspend fun validar(perfilId: Long, renovacion: Renovacion) {
        val tratamiento = requireNotNull(baseDeDatos.tratamientoDao().buscarPorId(renovacion.tratamientoId)) { "El tratamiento no existe" }
        require(tratamiento.perfilId == perfilId) { "La renovación no pertenece al perfil" }
        fecha(renovacion.fechaPrevista)
        require(renovacion.diasAntelacion >= 0) { "La antelación no puede ser negativa" }
    }

    suspend fun insertar(perfilId: Long, renovacion: Renovacion): Long = baseDeDatos.withTransaction {
        require(renovacion.id == 0L) { "La renovación debe ser nueva" }
        validar(perfilId, renovacion)
        dao.insertar(renovacion)
    }

    suspend fun buscarPorId(perfilId: Long, id: Long): Renovacion? {
        val renovacion = dao.buscarPorId(id) ?: return null
        validar(perfilId, renovacion)
        return renovacion
    }

    suspend fun actualizar(perfilId: Long, renovacion: Renovacion) = baseDeDatos.withTransaction {
        requireNotNull(buscarPorId(perfilId, renovacion.id)) { "La renovación no existe" }
        validar(perfilId, renovacion)
        dao.actualizar(renovacion)
    }

    suspend fun eliminar(perfilId: Long, id: Long) = baseDeDatos.withTransaction {
        dao.eliminar(requireNotNull(buscarPorId(perfilId, id)) { "La renovación no existe" })
    }

    // Completar una receta no significa recibir medicamentos.
    suspend fun marcarComoCompletada(perfilId: Long, id: Long) = baseDeDatos.withTransaction {
        val renovacion = requireNotNull(buscarPorId(perfilId, id)) { "La renovación no existe" }
        if (!renovacion.completada) dao.marcarComoCompletada(id)
        Unit
    }

    fun obtenerPorPerfil(perfilId: Long): Flow<List<Renovacion>> = dao.obtenerPorPerfil(perfilId)
    fun obtenerPorTratamiento(perfilId: Long, tratamientoId: Long): Flow<List<Renovacion>> =
        dao.obtenerPorPerfil(perfilId).map { lista -> lista.filter { it.tratamientoId == tratamientoId } }
    fun obtenerPendientes(perfilId: Long): Flow<List<Renovacion>> = dao.obtenerPendientes(perfilId)
    fun obtenerCompletadas(perfilId: Long): Flow<List<Renovacion>> = dao.obtenerCompletadas(perfilId)
    fun obtenerEntreFechas(perfilId: Long, desde: String, hasta: String): Flow<List<Renovacion>> {
        require(!fecha(desde).isAfter(fecha(hasta))) { "Intervalo incorrecto" }
        return dao.obtenerEntreFechas(perfilId, desde, hasta)
    }
    fun obtenerProximas(perfilId: Long, hoy: String): Flow<List<Renovacion>> {
        val actual = fecha(hoy)
        return dao.obtenerPendientes(perfilId).map { lista -> lista.filter {
            val prevista = fecha(it.fechaPrevista)
            !actual.isAfter(prevista) && !actual.isBefore(prevista.minusDays(it.diasAntelacion.toLong()))
        } }
    }
    fun obtenerVencidas(perfilId: Long, hoy: String): Flow<List<Renovacion>> {
        val actual = fecha(hoy)
        return dao.obtenerPendientes(perfilId).map { lista -> lista.filter { fecha(it.fechaPrevista).isBefore(actual) } }
    }
    fun obtenerConMedicamento(perfilId: Long): Flow<List<RenovacionConMedicamento>> =
        baseDeDatos.renovacionDao().obtenerConMedicamento(perfilId)
}
