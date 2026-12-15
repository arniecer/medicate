package com.medicate.app.data

import androidx.room.withTransaction
import com.medicate.app.data.local.database.AppDatabase
import com.medicate.app.data.local.entity.*
import com.medicate.app.data.repository.AppRepositorio
import java.time.LocalDate
import kotlinx.coroutines.flow.first

// Solo existe en debug. Las cantidades son ficticias, no pautas médicas.
object DatosPrueba {
    suspend fun cargar(base: AppDatabase, repositorios: AppRepositorio, hoy: LocalDate = LocalDate.now()) {
        base.withTransaction {
            // La comprobación y la carga son atómicas, incluso si se solicitan dos veces.
            if (repositorios.perfilRepositorio.obtenerTodos().first().isNotEmpty() ||
                repositorios.medicamentoRepositorio.obtenerTodos().first().isNotEmpty()) return@withTransaction
            val perfil = base.perfilDao().insertar(Perfil(nombre = "Alejandro García"))
            val nombres = listOf("Paracetamol", "Enalapril", "Omeprazol", "Atorvastatina", "Metformina")
            val nota = "Demostración ficticia para probar la aplicación. No es una pauta médica ni una recomendación sanitaria."
            nombres.forEachIndexed { indice, nombre ->
                val unidad = if (indice == 2) "cápsula" else "comprimido"
                val medicamento = base.medicamentoDao().insertar(Medicamento(nombre = nombre,
                    principioActivo = nombre, formato = if (indice == 2) "Cápsulas" else "Comprimidos"))
                base.inventarioDao().insertar(Inventario(perfilId = perfil, medicamentoId = medicamento,
                    cantidadActual = listOf(20.0, 2.0, 12.0, 1.0, 30.0)[indice], cantidadMinima = 5.0, unidad = unidad))
                val tratamiento = base.tratamientoDao().insertar(Tratamiento(perfilId = perfil, medicamentoId = medicamento,
                    fechaInicio = hoy.minusDays(14).toString(), fechaFin = hoy.plusDays(30L + indice * 7).toString(), instrucciones = nota))
                val horas = listOf(listOf("08:00", "18:00"), listOf("10:00"), listOf("07:30"), listOf("21:00"), listOf("09:00", "20:00"))[indice]
                horas.forEach { hora -> base.horarioDao().insertar(Horario(tratamientoId = tratamiento,
                    hora = hora, diasSemana = if (indice == 0) "1,3,5" else "1,2,3,4,5,6,7", cantidadPorToma = 1.0, unidad = unidad)) }
                base.renovacionDao().insertar(Renovacion(tratamientoId = tratamiento,
                    fechaPrevista = hoy.plusDays(listOf(2L, -1L, 7L, 1L, 20L)[indice]).toString(),
                    completada = indice == 4, notas = nota))
            }
            repositorios.tomaRepositorio.generarParaPeriodo(perfil, hoy.minusDays(7).toString(), hoy.plusDays(7).toString())
            val anteriores = repositorios.tomaRepositorio.obtenerPorFecha(perfil, hoy.minusDays(1).toString()).first()
            anteriores.firstOrNull()?.let { repositorios.tomaRepositorio.registrarToma(perfil, it.id, it.fechaProgramada, it.horaProgramada) }
            anteriores.lastOrNull()?.let { repositorios.tomaRepositorio.omitirToma(perfil, it.id) }
        }
    }
}
