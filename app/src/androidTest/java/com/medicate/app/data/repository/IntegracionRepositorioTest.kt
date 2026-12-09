package com.medicate.app.data.repository

import android.database.sqlite.SQLiteException
import org.junit.Assert.assertNull
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.medicate.app.data.local.database.AppDatabase
import com.medicate.app.data.local.entity.Perfil
import com.medicate.app.data.local.entity.Medicamento
import com.medicate.app.data.local.entity.Toma
import com.medicate.app.data.local.entity.Tratamiento
import com.medicate.app.data.local.entity.Horario
import com.medicate.app.data.local.entity.Renovacion
import com.medicate.app.data.local.entity.Inventario
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Before
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class IntegracionRepositorioTest {
    private lateinit var base: AppDatabase
    private lateinit var app: AppRepositorio
    private var perfil = 0L
    private var otro = 0L
    private var medicamento = 0L
    private var tratamiento = 0L

    @Before
    fun preparar() = runBlocking {
        base = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, AppDatabase::class.java).build()
        app = AppRepositorio(base)
        perfil = app.perfilRepositorio.insertar(Perfil(nombre = "Ficticio"))
        otro = app.perfilRepositorio.insertar(Perfil(nombre = "Otro"))
        medicamento = app.medicamentoRepositorio.insertar(Medicamento(nombre = "Ejemplo"))
        tratamiento = app.tratamientoRepositorio.crearConHorarios(
            Tratamiento(perfilId = perfil, medicamentoId = medicamento, fechaInicio = "2026-01-01"),
            listOf(Horario(tratamientoId = 0, hora = "08:00", diasSemana = "1,2,3,4,5,6,7", cantidadPorToma = 1.0, unidad = "comprimido"))
        )
    }

    @After
    fun cerrar() { base.close() }

    @Test
    fun renovacionCompletaUnaVezSinReponer() = runBlocking {
        val repo = app.renovacionRepositorio
        app.inventarioRepositorio.insertar(Inventario(perfilId = perfil, medicamentoId = medicamento, cantidadActual = 3.0, unidad = "comprimido"))
        val id = repo.insertar(perfil, Renovacion(tratamientoId = tratamiento, fechaPrevista = "2026-12-10"))
        assertEquals(1, repo.obtenerPendientes(perfil).first().size)
        assertEquals(1, repo.obtenerProximas(perfil, "2026-12-09").first().size)
        assertEquals(1, repo.obtenerVencidas(perfil, "2026-12-11").first().size)
        repo.marcarComoCompletada(perfil, id)
        repo.marcarComoCompletada(perfil, id)
        assertTrue(repo.obtenerPendientes(perfil).first().isEmpty())
        assertEquals(1, repo.obtenerCompletadas(perfil).first().size)
        assertEquals(3.0, app.inventarioRepositorio.buscarPorPerfilYMedicamento(perfil, medicamento)!!.cantidadActual, 0.0)
    }

    @Test
    fun renovacionValidaFechaAntelacionYPropiedad() = runBlocking {
        val repo = app.renovacionRepositorio
        for (r in listOf(Renovacion(tratamientoId = tratamiento, fechaPrevista = "2026-02-30"), Renovacion(tratamientoId = tratamiento, fechaPrevista = "2026-12-10", diasAntelacion = -1))) {
            rechazar { repo.insertar(perfil, r) }
        }
        val id = repo.insertar(perfil, Renovacion(tratamientoId = tratamiento, fechaPrevista = "2026-12-10"))
        rechazar { repo.marcarComoCompletada(otro, id) }
        rechazar { repo.eliminar(otro, id) }
        assertTrue(repo.obtenerPorPerfil(otro).first().isEmpty())
        assertEquals(false, repo.buscarPorId(perfil, id)!!.completada)
    }

    @Test
    fun relacionesFiltranPerfilYCompartenBase() = runBlocking {
        app.tomaRepositorio.generarParaPeriodo(perfil, "2026-12-01", "2026-12-01")
        app.inventarioRepositorio.insertar(Inventario(perfilId = perfil, medicamentoId = medicamento, unidad = "comprimido"))
        app.renovacionRepositorio.insertar(perfil, Renovacion(tratamientoId = tratamiento, fechaPrevista = "2026-12-10"))
        assertEquals("Ejemplo", app.tratamientoRepositorio.obtenerConMedicamento(perfil).first().single().nombreMedicamento)
        assertEquals("Ejemplo", app.tomaRepositorio.obtenerDelDiaConMedicamento(perfil, "2026-12-01").first().single().nombreMedicamento)
        assertEquals("Ejemplo", app.inventarioRepositorio.obtenerConMedicamento(perfil).first().single().nombreMedicamento)
        assertEquals("Ejemplo", app.renovacionRepositorio.obtenerConMedicamento(perfil).first().single().nombreMedicamento)
        assertTrue(app.tomaRepositorio.obtenerConMedicamento(otro).first().isEmpty())
        assertTrue(app.tratamientoRepositorio.obtenerConMedicamento(otro).first().isEmpty())
        assertTrue(app.inventarioRepositorio.obtenerConMedicamento(otro).first().isEmpty())
        assertTrue(app.renovacionRepositorio.obtenerConMedicamento(otro).first().isEmpty())
        assertEquals(perfil, base.perfilDao().buscarPorId(perfil)!!.id)
    }

    @Test
    fun editarAntesDeGenerarYConservarHistorialAlFinalizar() = runBlocking {
        val repo = app.tratamientoRepositorio
        val original = repo.buscarPorId(perfil, tratamiento)!!
        repo.actualizar(perfil, original.copy(instrucciones = "Con agua"))
        assertEquals("Con agua", repo.buscarPorId(perfil, tratamiento)!!.instrucciones)
        val horario = repo.obtenerHorarios(perfil, tratamiento).first().single()
        repo.modificarHorario(perfil, horario.copy(hora = "09:00"))
        app.tomaRepositorio.generarParaPeriodo(perfil, "2026-01-01", "2026-01-01")
        val toma = app.tomaRepositorio.obtenerPorPerfil(perfil).first().single()
        app.tomaRepositorio.omitirToma(perfil, toma.id)
        rechazar { repo.modificarHorario(perfil, horario) }
        app.tomaRepositorio.generarParaPeriodo(perfil, "9999-12-30", "9999-12-30")
        repo.finalizar(perfil, tratamiento)
        assertEquals(listOf(toma.copy(estado = "omitida")), app.tomaRepositorio.obtenerPorPerfil(perfil).first())
        assertEquals(false, repo.buscarPorId(perfil, tratamiento)!!.activo)
        assertEquals(0, app.tomaRepositorio.generarParaPeriodo(perfil, "9999-12-30", "9999-12-30"))
    }

    @Test
    fun consultasPuntualesNoExponenOtroPerfil() = runBlocking {
        val tratamientos = app.tratamientoRepositorio
        val tomas = app.tomaRepositorio
        tomas.generarParaPeriodo(perfil, "2026-01-01", "2026-01-01")
        val toma = tomas.obtenerPorPerfil(perfil).first().single()
        assertEquals(tratamiento, tratamientos.buscarPorId(perfil, tratamiento)!!.id)
        assertEquals(toma, tomas.buscarPorId(perfil, toma.id))
        assertEquals(1, tratamientos.obtenerHorarios(perfil, tratamiento).first().size)
        assertNull(tratamientos.buscarPorId(otro, tratamiento))
        assertNull(tomas.buscarPorId(otro, toma.id))
        assertTrue(tratamientos.obtenerHorarios(otro, tratamiento).first().isEmpty())
        assertNull(tratamientos.buscarPorId(perfil, -1))
        assertNull(tomas.buscarPorId(perfil, -1))
        assertTrue(tratamientos.obtenerHorarios(perfil, -1).first().isEmpty())
    }

    @Test
    fun fechasSeEditanSoloSinTomasYConValoresValidos() = runBlocking {
        val repo = app.tratamientoRepositorio
        val original = repo.buscarPorId(perfil, tratamiento)!!
        val nuevo = original.copy(fechaInicio = "2026-02-01", fechaFin = "2026-02-10")
        repo.actualizar(perfil, nuevo)
        assertEquals(nuevo, repo.buscarPorId(perfil, tratamiento))
        rechazar { repo.actualizar(perfil, nuevo.copy(fechaInicio = "2026-02-30")) }
        rechazar { repo.actualizar(perfil, nuevo.copy(fechaFin = "2026-01-31")) }
        rechazar { repo.actualizar(otro, nuevo.copy(instrucciones = "Ajeno")) }
        assertEquals(nuevo, repo.buscarPorId(perfil, tratamiento))
        app.tomaRepositorio.generarParaPeriodo(perfil, "2026-02-01", "2026-02-01")
        val tomas = app.tomaRepositorio.obtenerPorPerfil(perfil).first()
        rechazar { repo.actualizar(perfil, nuevo.copy(fechaFin = "2026-02-12")) }
        assertEquals(nuevo, repo.buscarPorId(perfil, tratamiento))
        assertEquals(tomas, app.tomaRepositorio.obtenerPorPerfil(perfil).first())
        repo.actualizar(perfil, nuevo.copy(instrucciones = "Con agua"))
        assertEquals("Con agua", repo.buscarPorId(perfil, tratamiento)!!.instrucciones)
    }

    @Test
    fun desactivarConservaPasadasYRegistradasSinPermitirOtroPerfil() = runBlocking {
        val repo = app.tratamientoRepositorio
        val horario = repo.obtenerHorarios(perfil, tratamiento).first().single()
        val tomas = prepararTomasParaCierre()
        rechazar { repo.desactivarHorario(otro, horario.id) }
        rechazar { repo.finalizar(otro, tratamiento) }
        assertEquals(tomas, app.tomaRepositorio.obtenerPorPerfil(perfil).first())
        assertEquals(horario, repo.obtenerHorarios(perfil, tratamiento).first().single())
        repo.desactivarHorario(perfil, horario.id)
        repo.desactivarHorario(perfil, horario.id)
        val conservadas = tomas.filter { it.fechaProgramada != "9999-12-30" }
        assertEquals(conservadas, app.tomaRepositorio.obtenerPorPerfil(perfil).first())
        assertEquals(false, repo.obtenerHorarios(perfil, tratamiento).first().single().activo)
        assertEquals(0, app.tomaRepositorio.generarParaPeriodo(perfil, "9999-12-30", "9999-12-30"))
    }

    @Test
    fun finalizarConservaPasadasYRegistradas() = runBlocking {
        val tomas = prepararTomasParaCierre()
        app.tratamientoRepositorio.finalizar(perfil, tratamiento)
        app.tratamientoRepositorio.finalizar(perfil, tratamiento)
        assertEquals(tomas.filter { it.fechaProgramada != "9999-12-30" }, app.tomaRepositorio.obtenerPorPerfil(perfil).first())
        assertEquals(false, app.tratamientoRepositorio.buscarPorId(perfil, tratamiento)!!.activo)
        assertEquals(false, app.tratamientoRepositorio.obtenerHorarios(perfil, tratamiento).first().single().activo)
    }

    @Test
    fun falloDeBorradoRevierteDesactivacionYFinalizacion() = runBlocking {
        val tomas = prepararTomasParaCierre()
        val repo = app.tratamientoRepositorio
        val anterior = repo.buscarPorId(perfil, tratamiento)
        val horario = repo.obtenerHorarios(perfil, tratamiento).first().single()
        // Simula un error real después de actualizar el tratamiento o el horario.
        base.openHelper.writableDatabase.execSQL("""
            CREATE TRIGGER fallo_borrado BEFORE DELETE ON Toma
            BEGIN SELECT RAISE(ABORT, 'Fallo de prueba'); END
        """.trimIndent())
        val operaciones: List<suspend () -> Unit> = listOf(
            { repo.desactivarHorario(perfil, horario.id) },
            { repo.finalizar(perfil, tratamiento) }
        )
        for (operacion in operaciones) {
            try {
                operacion()
                fail("Se esperaba un error de escritura")
            } catch (error: SQLiteException) {
                assertEquals(anterior, repo.buscarPorId(perfil, tratamiento))
                assertEquals(horario, repo.obtenerHorarios(perfil, tratamiento).first().single())
                assertEquals(tomas, app.tomaRepositorio.obtenerPorPerfil(perfil).first())
            }
        }
    }

    private suspend fun prepararTomasParaCierre(): List<Toma> {
        val repo = app.tomaRepositorio
        repo.generarParaPeriodo(perfil, "2026-01-01", "2026-01-01")
        repo.generarParaPeriodo(perfil, "9999-12-28", "9999-12-30")
        val futuras = repo.obtenerEntreFechas(perfil, "9999-12-28", "9999-12-30").first()
        repo.registrarToma(perfil, futuras[0].id, "2026-01-01", "08:00")
        repo.omitirToma(perfil, futuras[1].id)
        return repo.obtenerPorPerfil(perfil).first()
    }

    private suspend fun rechazar(operacion: suspend () -> Unit) {
        try { operacion(); fail("Se esperaba validación") }
        catch (error: IllegalArgumentException) { assertTrue(!error.message.isNullOrBlank()) }
    }
}
