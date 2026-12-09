package com.medicate.app.data.repository

import com.medicate.app.data.local.relation.TomaConMedicamento

import androidx.room.withTransaction
import com.medicate.app.data.local.database.AppDatabase
import com.medicate.app.data.local.entity.Horario
import com.medicate.app.data.local.entity.Toma
import com.medicate.app.data.local.entity.Tratamiento
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeParseException
import kotlinx.coroutines.flow.Flow

class TomaRepositorio(private val baseDeDatos: AppDatabase) {
    private val tomaDao = baseDeDatos.tomaDao()

    suspend fun buscarPorId(perfilId: Long, id: Long): Toma? =
        tomaDao.buscarPorIdYPerfil(perfilId, id)

    fun obtenerPorPerfil(perfilId: Long): Flow<List<Toma>> = tomaDao.obtenerPorPerfil(perfilId)

    fun obtenerPorFecha(perfilId: Long, fecha: String): Flow<List<Toma>> {
        validarFecha(fecha)
        return tomaDao.obtenerPorFecha(perfilId, fecha)
    }

    fun obtenerPendientes(perfilId: Long): Flow<List<Toma>> = tomaDao.obtenerPendientes(perfilId)

    fun obtenerRealizadas(perfilId: Long): Flow<List<Toma>> = tomaDao.obtenerRealizadas(perfilId)

    fun obtenerHistorial(perfilId: Long): Flow<List<Toma>> = tomaDao.obtenerHistorial(perfilId)

    fun obtenerEntreFechas(perfilId: Long, desde: String, hasta: String): Flow<List<Toma>> {
        require(!validarFecha(desde).isAfter(validarFecha(hasta))) { "Intervalo incorrecto" }
        return tomaDao.obtenerEntreFechas(perfilId, desde, hasta)
    }

    // Registra una toma pendiente y descuenta su cantidad en una sola transacción.
    // La fecha y hora son las reales, no necesariamente las programadas.
    suspend fun registrarToma(
        perfilId: Long,
        tomaId: Long,
        fechaReal: String,
        horaReal: String
    ): ResultadoRegistroToma {
        validarFecha(fechaReal)
        validarHoraReal(horaReal)

        return baseDeDatos.withTransaction {
            val (toma, tratamiento) = obtenerTomaPendiente(perfilId, tomaId)

            require(toma.cantidadProgramada.isFinite() && toma.cantidadProgramada > 0) {
                "La cantidad de la toma no es válida"
            }
            require(toma.unidad.isNotBlank()) { "La unidad de la toma no es válida" }
            val inventario = baseDeDatos.inventarioDao().buscarPorPerfilYMedicamento(
                perfilId, tratamiento.medicamentoId
            )
            // Una discrepancia de stock no impide registrar lo que ya ha ocurrido.
            val discrepancia = when {
                inventario == null -> DiscrepanciaInventario.SinInventario
                toma.unidad.trim() != inventario.unidad.trim() -> DiscrepanciaInventario.UnidadesIncompatibles
                !inventario.cantidadActual.isFinite() || inventario.cantidadActual < toma.cantidadProgramada ->
                    DiscrepanciaInventario.StockInsuficiente
                else -> null
            }
            if (discrepancia == null) {
                InventarioRepositorio(baseDeDatos).descontarCantidad(
                    perfilId, tratamiento.medicamentoId, toma.cantidadProgramada
                )
            }
            tomaDao.actualizar(toma.copy(
                estado = "tomada", fechaReal = fechaReal, horaReal = horaReal
            ))
            ResultadoRegistroToma(discrepancia)
        }
    }

    // Una toma omitida no consume inventario.
    suspend fun omitirToma(perfilId: Long, tomaId: Long) {
        baseDeDatos.withTransaction {
            val (toma, _) = obtenerTomaPendiente(perfilId, tomaId)
            tomaDao.actualizar(toma.copy(estado = "omitida", fechaReal = null, horaReal = null))
        }
    }

    // Comprueba el perfil y el estado. Devuelve la toma junto con su tratamiento.
    private suspend fun obtenerTomaPendiente(
        perfilId: Long, tomaId: Long
    ): Pair<Toma, Tratamiento> {
        val toma = requireNotNull(tomaDao.buscarPorId(tomaId)) { "La toma no existe" }
        val horario = requireNotNull(baseDeDatos.horarioDao().buscarPorId(toma.horarioId)) {
            "El horario no existe"
        }
        val tratamiento = requireNotNull(
            baseDeDatos.tratamientoDao().buscarPorId(horario.tratamientoId)
        ) { "El tratamiento no existe" }
        require(tratamiento.perfilId == perfilId) { "La toma no pertenece al perfil" }
        require(toma.estado == "pendiente") { "La toma ya ha sido registrada" }
        return Pair(toma, tratamiento)
    }

    // Comprueba el formato de la hora y que sea una hora válida.
    private fun validarHoraReal(hora: String) {
        require(Regex("[0-9]{2}:[0-9]{2}").matches(hora)) {
            "La hora debe tener formato HH:mm"
        }
        try {
            LocalTime.parse(hora)
        } catch (error: DateTimeParseException) {
            throw IllegalArgumentException("La hora no es válida: $hora", error)
        }
    }

    suspend fun generarParaPeriodo(perfilId: Long, desde: String, hasta: String): Int {
        val inicioPeriodo = validarFecha(desde)
        val finPeriodo = validarFecha(hasta)
        require(!inicioPeriodo.isAfter(finPeriodo)) { "Desde no puede ser posterior a hasta" }

        return baseDeDatos.withTransaction {
            require(baseDeDatos.perfilDao().buscarPorId(perfilId) != null) { "El perfil no existe" }
            var insertadas = 0
            val tratamientos = baseDeDatos.tratamientoDao().obtenerActivosParaGenerar(perfilId)
            for (tratamiento in tratamientos) {
                val inicioTratamiento = validarFecha(tratamiento.fechaInicio)
                val finTratamiento = tratamiento.fechaFin?.let { validarFecha(it) }
                require(finTratamiento == null || !finTratamiento.isBefore(inicioTratamiento)) {
                    "La fecha de fin del tratamiento no puede ser anterior a su inicio"
                }
                val inicio = maxOf(inicioPeriodo, inicioTratamiento)
                val fin = minOf(finPeriodo, finTratamiento ?: finPeriodo)
                val horarios = baseDeDatos.horarioDao().obtenerActivosParaGenerar(tratamiento.id)
                for (horario in horarios) {
                    val dias = validarHorario(horario)
                    insertadas += generarParaHorario(horario, dias, inicio, fin)
                }
            }
            insertadas
        }
    }

    private suspend fun generarParaHorario(
        horario: Horario,
        dias: Set<Int>,
        inicio: LocalDate,
        fin: LocalDate
    ): Int {
        var insertadas = 0
        var fecha = inicio
        while (!fecha.isAfter(fin)) {
            if (fecha.dayOfWeek.value in dias) {
                val toma = Toma(
                    id = 0,
                    horarioId = horario.id,
                    fechaProgramada = fecha.toString(),
                    horaProgramada = horario.hora,
                    cantidadProgramada = horario.cantidadPorToma,
                    unidad = horario.unidad,
                    estado = "pendiente",
                    fechaReal = null,
                    horaReal = null
                )
                if (tomaDao.insertarSiNoExiste(toma) != -1L) insertadas++
            }
            if (fecha == fin) break
            fecha = fecha.plusDays(1)
        }
        return insertadas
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

    private fun validarHorario(horario: Horario): Set<Int> {
        require(Regex("[0-9]{2}:[0-9]{2}").matches(horario.hora)) {
            "El horario ${horario.id} debe tener una hora con formato HH:mm"
        }
        try {
            LocalTime.parse(horario.hora)
        } catch (error: DateTimeParseException) {
            throw IllegalArgumentException("La hora del horario ${horario.id} no es válida", error)
        }
        require(Regex("[1-7](,[1-7])*").matches(horario.diasSemana)) {
            "Los días del horario ${horario.id} deben ser números del 1 al 7 separados por comas"
        }
        val dias = horario.diasSemana.split(",").map { it.toInt() }
        require(dias.size == dias.toSet().size) { "El horario ${horario.id} tiene días repetidos" }
        require(horario.cantidadPorToma.isFinite() && horario.cantidadPorToma > 0) {
            "La cantidad del horario ${horario.id} debe ser finita y mayor que cero"
        }
        require(horario.unidad.isNotBlank()) { "La unidad del horario ${horario.id} no puede estar vacía" }
        return dias.toSet()
    }
    fun obtenerConMedicamento(perfilId: Long): Flow<List<TomaConMedicamento>> =
        baseDeDatos.tomaDao().obtenerConMedicamento(perfilId)
    fun obtenerDelDiaConMedicamento(perfilId: Long, fecha: String): Flow<List<TomaConMedicamento>> {
        validarFecha(fecha)
        return tomaDao.obtenerDelDiaConMedicamento(perfilId, fecha)
    }

    fun obtenerHistorialConMedicamento(perfilId: Long): Flow<List<TomaConMedicamento>> =
        tomaDao.obtenerHistorialConMedicamento(perfilId)
}
