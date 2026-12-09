package com.medicate.app.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.medicate.app.data.local.database.AppDatabase
import com.medicate.app.data.local.entity.Horario
import com.medicate.app.data.local.entity.Medicamento
import com.medicate.app.data.local.entity.Perfil
import com.medicate.app.data.local.entity.Tratamiento
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TomaRepositorioTest {
    private val nombreBase = "medicate-tomas-prueba.db"
    private lateinit var contexto: Context
    private lateinit var base: AppDatabase
    private lateinit var repositorio: TomaRepositorio
    private lateinit var tratamiento: Tratamiento
    private val horario = Horario(tratamientoId = 0, hora = "08:00",
        diasSemana = "1,2,3,4,5,6,7", cantidadPorToma = 1.0, unidad = "comprimido")

    @Before
    fun preparar() = runBlocking {
        contexto = InstrumentationRegistry.getInstrumentation().targetContext
        contexto.deleteDatabase(nombreBase)
        base = Room.databaseBuilder(contexto, AppDatabase::class.java, nombreBase).build()
        repositorio = TomaRepositorio(base)
        val perfil = base.perfilDao().insertar(Perfil(nombre = "Perfil ficticio"))
        val medicamento = base.medicamentoDao().insertar(Medicamento(nombre = "Medicamento ficticio"))
        tratamiento = Tratamiento(perfilId = perfil, medicamentoId = medicamento, fechaInicio = "2026-12-01")
    }

    @After
    fun limpiar() {
        try { base.close() } finally { contexto.deleteDatabase(nombreBase) }
    }

    private suspend fun crear(
        pauta: Tratamiento = tratamiento,
        horarios: List<Horario> = listOf(horario)
    ): Long = TratamientoRepositorio(base).crearConHorarios(pauta, horarios)

    @Test
    fun diarioRepeticionSolapamientoYConsultas() = runBlocking {
        crear()
        val perfil = tratamiento.perfilId
        assertEquals(3, repositorio.generarParaPeriodo(perfil, "2026-12-01", "2026-12-03"))
        assertEquals(0, repositorio.generarParaPeriodo(perfil, "2026-12-01", "2026-12-03"))
        assertEquals(2, repositorio.generarParaPeriodo(perfil, "2026-12-03", "2026-12-05"))
        val tomas = repositorio.obtenerPorPerfil(perfil).first()
        assertEquals(listOf("2026-12-01", "2026-12-02", "2026-12-03", "2026-12-04", "2026-12-05"), tomas.map { it.fechaProgramada })
        assertTrue(tomas.all { it.estado == "pendiente" && it.fechaReal == null && it.horaReal == null && it.cantidadProgramada == 1.0 && it.unidad == "comprimido" })
        assertEquals(tomas.first(), repositorio.buscarPorId(tratamiento.perfilId, tomas.first().id))
        assertEquals(5, repositorio.obtenerPendientes(perfil).first().size)
        assertEquals(1, repositorio.obtenerPorFecha(perfil, "2026-12-02").first().size)
        assertEquals(2, repositorio.obtenerEntreFechas(perfil, "2026-12-02", "2026-12-03").first().size)
    }

    @Test
    fun lunesYMiercolesConDosHorarios() = runBlocking {
        crear(horarios = listOf(horario.copy(diasSemana = "1,3"), horario.copy(hora = "20:00", diasSemana = "1,3")))
        assertEquals(4, repositorio.generarParaPeriodo(tratamiento.perfilId, "2026-12-07", "2026-12-13"))
        val tomas = repositorio.obtenerPorPerfil(tratamiento.perfilId).first()
        assertEquals(listOf("2026-12-07", "2026-12-07", "2026-12-09", "2026-12-09"), tomas.map { it.fechaProgramada })
        assertEquals(listOf("08:00", "20:00", "08:00", "20:00"), tomas.map { it.horaProgramada })
        assertEquals(2, tomas.map { it.horarioId }.toSet().size)
    }

    @Test
    fun respetaVigenciaYUnSoloDia() = runBlocking {
        crear(tratamiento.copy(fechaInicio = "2026-12-03", fechaFin = "2026-12-05"))
        assertEquals(0, repositorio.generarParaPeriodo(tratamiento.perfilId, "2026-11-01", "2026-11-30"))
        assertEquals(1, repositorio.generarParaPeriodo(tratamiento.perfilId, "2026-12-03", "2026-12-03"))
        assertEquals(2, repositorio.generarParaPeriodo(tratamiento.perfilId, "2026-12-01", "2026-12-10"))
        assertEquals(listOf("2026-12-03", "2026-12-04", "2026-12-05"), repositorio.obtenerPorPerfil(tratamiento.perfilId).first().map { it.fechaProgramada })
    }

    @Test
    fun excluyeInactivosYOtrosPerfiles() = runBlocking {
        crear(tratamiento.copy(activo = false))
        crear(horarios = listOf(horario.copy(activo = false)))
        val otroPerfil = base.perfilDao().insertar(Perfil(nombre = "Otro perfil"))
        crear(tratamiento.copy(perfilId = otroPerfil))
        assertEquals(0, repositorio.generarParaPeriodo(tratamiento.perfilId, "2026-12-01", "2026-12-03"))
        assertTrue(repositorio.obtenerPorPerfil(otroPerfil).first().isEmpty())
        assertEquals(3, repositorio.generarParaPeriodo(otroPerfil, "2026-12-01", "2026-12-03"))
        assertTrue(repositorio.obtenerPorPerfil(tratamiento.perfilId).first().isEmpty())
    }

    @Test
    fun conservaTomaRealizadaCompleta() = runBlocking {
        crear()
        val perfil = tratamiento.perfilId
        repositorio.generarParaPeriodo(perfil, "2026-12-01", "2026-12-01")
        val tomada = repositorio.obtenerPorPerfil(perfil).first().single().copy(
            estado = "tomada", cantidadProgramada = 2.0, fechaReal = "2026-12-01", horaReal = "08:15")
        base.tomaDao().actualizar(tomada)
        assertEquals(0, repositorio.generarParaPeriodo(perfil, "2026-12-01", "2026-12-01"))
        assertEquals(tomada, repositorio.buscarPorId(tratamiento.perfilId, tomada.id))
        assertEquals(listOf(tomada), repositorio.obtenerRealizadas(perfil).first())
        assertEquals(listOf(tomada), repositorio.obtenerHistorial(perfil).first())
    }

    @Test
    fun rechazaIntervalosInvalidosYPerfilInexistente() = runBlocking {
        crear()
        for ((desde, hasta) in listOf("2026-12-03" to "2026-12-01", "2026-02-30" to "2026-12-01", "2026-2-01" to "2026-12-01", "2026-12-01" to "incorrecta")) {
            rechazar { repositorio.generarParaPeriodo(tratamiento.perfilId, desde, hasta) }
        }
        rechazar { repositorio.generarParaPeriodo(999, "2026-12-01", "2026-12-03") }
        assertTrue(repositorio.obtenerPorPerfil(tratamiento.perfilId).first().isEmpty())
    }

    @Test
    fun horarioInvalidoRevierteLasTomasAnteriores() = runBlocking {
        val id = crear()
        val invalidos = listOf(
            horario.copy(hora = "24:00"), horario.copy(hora = "8:00"),
            horario.copy(diasSemana = "1,1"), horario.copy(diasSemana = "8"),
            horario.copy(cantidadPorToma = 0.0), horario.copy(cantidadPorToma = Double.POSITIVE_INFINITY),
            horario.copy(unidad = " ")
        )
        for (invalido in invalidos) {
            val horarioId = base.horarioDao().insertar(invalido.copy(tratamientoId = id))
            rechazar { repositorio.generarParaPeriodo(tratamiento.perfilId, "2026-12-01", "2026-12-03") }
            assertTrue(repositorio.obtenerPorPerfil(tratamiento.perfilId).first().isEmpty())
            base.horarioDao().eliminar(invalido.copy(id = horarioId, tratamientoId = id))
        }
    }

    private suspend fun rechazar(operacion: suspend () -> Unit) {
        try {
            operacion()
            fail("Se esperaba un error de validación")
        } catch (error: IllegalArgumentException) {
            assertFalse(error.message.isNullOrBlank())
        }
    }
}
