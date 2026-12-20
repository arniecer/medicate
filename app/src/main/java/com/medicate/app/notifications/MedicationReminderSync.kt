package com.medicate.app.notifications

import android.content.Context
import com.medicate.app.data.local.database.AppDatabase
import com.medicate.app.data.local.entity.Horario
import com.medicate.app.data.local.entity.Renovacion
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Coordina la programación y cancelación de alarmas locales a partir de los datos de Room,
 * reutilizando [MedicationReminderApi] sin modificar los repositorios existentes.
 */
class MedicationReminderSync(
    private val context: Context,
    private val database: AppDatabase
) {
    private val appContext = context.applicationContext

    suspend fun sincronizarTodasLasAlarmas(): Boolean = withContext(Dispatchers.IO) {
        val ahora = LocalDateTime.now()
        var todasExactas = true

        val perfiles = database.perfilDao().obtenerTodos().first()
        for (perfil in perfiles) {
            val tratamientosActivos = database.tratamientoDao().obtenerActivosParaGenerar(perfil.id)
            for (tratamiento in tratamientosActivos) {
                val nombreMed = database.medicamentoDao()
                    .buscarPorId(tratamiento.medicamentoId)
                    ?.nombre
                    ?: "Medicamento"
                val horarios = database.horarioDao().obtenerActivosParaGenerar(tratamiento.id)
                for (horario in horarios) {
                    val trigger = calcularProximaOcurrencia(horario.hora, horario.diasSemana, ahora)
                    if (trigger != null) {
                        val exacta = programarHorario(horario, nombreMed, trigger)
                        if (!exacta) todasExactas = false
                    }
                }
            }

            val renovacionesPendientes = database.renovacionDao().obtenerPendientes(perfil.id).first()
            for (renovacion in renovacionesPendientes) {
                if (renovacion.diasAntelacion <= 0) {
                    cancelarRenovacion(renovacion.id)
                    continue
                }
                val trigger = calcularAvisoRenovacion(
                    fechaPrevista = renovacion.fechaPrevista,
                    diasAntelacion = renovacion.diasAntelacion,
                    ahora = ahora
                ) ?: continue
                val tratamiento = database.tratamientoDao().buscarPorId(renovacion.tratamientoId)
                val nombreMed = tratamiento?.let {
                    database.medicamentoDao().buscarPorId(it.medicamentoId)?.nombre
                } ?: "Medicamento"
                val exacta = programarRenovacion(renovacion, nombreMed, trigger)
                if (!exacta) todasExactas = false
            }
        }

        todasExactas
    }

    suspend fun programarHorariosDeTratamiento(tratamientoId: Long): Boolean = withContext(Dispatchers.IO) {
        val tratamiento = database.tratamientoDao().buscarPorId(tratamientoId) ?: return@withContext true
        if (!tratamiento.activo) {
            val horarios = database.horarioDao().obtenerPorTratamiento(tratamientoId).first()
            cancelarHorarios(horarios.map { it.id })
            return@withContext true
        }
        val nombreMed = database.medicamentoDao()
            .buscarPorId(tratamiento.medicamentoId)
            ?.nombre
            ?: "Medicamento"
        val ahora = LocalDateTime.now()
        var todasExactas = true
        val horarios = database.horarioDao().obtenerActivosParaGenerar(tratamientoId)
        for (horario in horarios) {
            val trigger = calcularProximaOcurrencia(horario.hora, horario.diasSemana, ahora)
            if (trigger != null) {
                val exacta = programarHorario(horario, nombreMed, trigger)
                if (!exacta) todasExactas = false
            }
        }
        todasExactas
    }

    suspend fun reprogramarHorario(horarioId: Long): Boolean = withContext(Dispatchers.IO) {
        val horario = database.horarioDao().buscarPorId(horarioId) ?: return@withContext true
        if (!horario.activo) {
            cancelarHorario(horario.id)
            return@withContext true
        }
        val tratamiento = database.tratamientoDao().buscarPorId(horario.tratamientoId) ?: return@withContext true
        if (!tratamiento.activo) {
            cancelarHorario(horario.id)
            return@withContext true
        }
        val nombreMed = database.medicamentoDao()
            .buscarPorId(tratamiento.medicamentoId)
            ?.nombre
            ?: "Medicamento"
        val trigger = calcularProximaOcurrencia(horario.hora, horario.diasSemana, LocalDateTime.now())
            ?: return@withContext true
        programarHorario(horario, nombreMed, trigger)
    }

    fun cancelarHorario(horarioId: Long) {
        MedicationReminderApi.cancelNotification(appContext, requestCodeHorario(horarioId))
    }

    fun cancelarHorarios(horarioIds: List<Long>) {
        horarioIds.forEach { cancelarHorario(it) }
    }

    fun cancelarRenovacion(renovacionId: Long) {
        MedicationReminderApi.cancelNotification(appContext, requestCodeRenovacion(renovacionId))
    }

    private fun programarHorario(horario: Horario, nombreMedicamento: String, triggerAtMillis: Long): Boolean {
        val requestCode = requestCodeHorario(horario.id)
        val dosis = formatearCantidad(horario.cantidadPorToma)
        return MedicationReminderApi.scheduleNotification(
            context = appContext,
            title = nombreMedicamento,
            message = "Toma de $dosis ${horario.unidad} a las ${horario.hora}",
            triggerAtMillis = triggerAtMillis,
            requestCode = requestCode
        )
    }

    private fun programarRenovacion(renovacion: Renovacion, nombreMedicamento: String, triggerAtMillis: Long): Boolean {
        val requestCode = requestCodeRenovacion(renovacion.id)
        return MedicationReminderApi.scheduleNotification(
            context = appContext,
            title = "Renovación próxima: $nombreMedicamento",
            message = "Fecha prevista de renovación: ${renovacion.fechaPrevista}",
            triggerAtMillis = triggerAtMillis,
            requestCode = requestCode
        )
    }

    private fun formatearCantidad(valor: Double): String =
        if (valor % 1.0 == 0.0) valor.toLong().toString() else valor.toString()

    companion object {
        private const val RENOVACION_REQUEST_CODE_BASE = 1_000_000
        private val HORA_AVISO_RENOVACION: LocalTime = LocalTime.of(9, 0)

        fun requestCodeHorario(horarioId: Long): Int = horarioId.toInt()
        fun requestCodeRenovacion(renovacionId: Long): Int =
            RENOVACION_REQUEST_CODE_BASE + renovacionId.toInt()

        internal fun calcularProximaOcurrencia(
            hora: String,
            diasSemana: String,
            ahora: LocalDateTime
        ): Long? {
            val localTime = runCatching { LocalTime.parse(hora.trim()) }.getOrNull() ?: return null
            val dias = diasSemana.split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .filter { it in 1..7 }
                .toSet()
            if (dias.isEmpty()) return null

            val zone = ZoneId.systemDefault()
            for (offset in 0L..7L) {
                val fecha = ahora.toLocalDate().plusDays(offset)
                if (fecha.dayOfWeek.value in dias) {
                    val candidata = LocalDateTime.of(fecha, localTime)
                    if (candidata.isAfter(ahora)) {
                        return candidata.atZone(zone).toInstant().toEpochMilli()
                    }
                }
            }
            return null
        }

        internal fun calcularAvisoRenovacion(
            fechaPrevista: String,
            diasAntelacion: Int,
            ahora: LocalDateTime
        ): Long? {
            val fecha = runCatching { LocalDate.parse(fechaPrevista.trim()) }.getOrNull() ?: return null
            val fechaAviso = fecha.minusDays(diasAntelacion.toLong())
            val momento = LocalDateTime.of(fechaAviso, HORA_AVISO_RENOVACION)
            if (!momento.isAfter(ahora)) return null
            return momento.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
    }
}
