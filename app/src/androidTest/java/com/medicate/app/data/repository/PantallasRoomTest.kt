package com.medicate.app.data.repository

import android.database.sqlite.SQLiteException
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.medicate.app.data.DatosPrueba
import com.medicate.app.data.local.database.AppDatabase
import com.medicate.app.data.local.entity.*
import com.medicate.app.viewmodel.interpretarDosis
import java.time.LocalDate
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PantallasRoomTest {
    private val contexto = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var base: AppDatabase
    private lateinit var app: AppRepositorio
    private val nombreBase = "integracion_pantallas_test.db"

    @Before fun abrir() {
        contexto.deleteDatabase(nombreBase)
        base = Room.databaseBuilder(contexto, AppDatabase::class.java, nombreBase).build()
        app = AppRepositorio(base)
    }
    @After fun cerrar() { base.close(); contexto.deleteDatabase(nombreBase) }

    private suspend fun alta(perfil: Long, nombre: String = "Prueba", fecha: String? = null): Long =
        app.guardarMedicamento(perfil, Medicamento(nombre = nombre), 12.5, 2.0, 0.5, "comprimido",
            listOf("08:00", "20:00"), setOf(1, 3, 5), fecha, fecha != null, "Ficticio")

    @Test fun demoCompletaRepetibleConcurrenteYPersistente() = runBlocking {
        val hoy = LocalDate.of(2026, 12, 14)
        coroutineScope {
            val uno = async { DatosPrueba.cargar(base, app, hoy) }
            val dos = async { DatosPrueba.cargar(base, app, hoy) }
            uno.await(); dos.await()
        }
        val perfil = app.perfilRepositorio.obtenerTodos().first().single()
        assertEquals("Alejandro García", perfil.nombre)
        assertEquals(setOf("Paracetamol", "Enalapril", "Omeprazol", "Atorvastatina", "Metformina"),
            app.medicamentoRepositorio.obtenerTodos().first().map { it.nombre }.toSet())
        val tratamientos = app.tratamientoRepositorio.obtenerConMedicamento(perfil.id).first()
        assertEquals(5, tratamientos.size)
        assertTrue(tratamientos.all { it.horarios.isNotEmpty() && it.tratamiento.fechaFin != null })
        assertEquals(5, app.inventarioRepositorio.obtenerPorPerfil(perfil.id).first().size)
        assertEquals(5, app.renovacionRepositorio.obtenerPorPerfil(perfil.id).first().size)
        assertTrue(app.inventarioRepositorio.obtenerConStockBajo(perfil.id).first().isNotEmpty())
        val tomas = app.tomaRepositorio.obtenerPorPerfil(perfil.id).first()
        assertTrue(tomas.any { it.estado == "tomada" })
        assertTrue(tomas.any { it.estado == "omitida" })
        assertTrue(tomas.any { it.estado == "pendiente" })
        base.close()
        base = Room.databaseBuilder(contexto, AppDatabase::class.java, nombreBase).build()
        app = AppRepositorio(base)
        DatosPrueba.cargar(base, app, hoy.plusDays(2))
        assertEquals(tomas, app.tomaRepositorio.obtenerPorPerfil(perfil.id).first())
        assertEquals(listOf(perfil), app.perfilRepositorio.obtenerTodos().first())
        base.openHelper.readableDatabase.query("PRAGMA foreign_key_check").use { assertEquals(0, it.count) }
    }

    @Test fun demoNoTocaBasesConDatos() = runBlocking {
        val perfil = app.perfilRepositorio.insertar(Perfil(nombre = "Existente"))
        DatosPrueba.cargar(base, app)
        assertEquals(listOf(Perfil(perfil, "Existente")), app.perfilRepositorio.obtenerTodos().first())
        assertTrue(app.medicamentoRepositorio.obtenerTodos().first().isEmpty())
    }

    @Test fun demoNoTocaCatalogoSinPerfiles() = runBlocking {
        val id = app.medicamentoRepositorio.insertar(Medicamento(nombre = "Existente"))
        DatosPrueba.cargar(base, app)
        assertTrue(app.perfilRepositorio.obtenerTodos().first().isEmpty())
        assertEquals(listOf(Medicamento(id, "Existente")), app.medicamentoRepositorio.obtenerTodos().first())
    }

    @Test fun altaCompletaAislaPerfilesYFechasDeReceta() = runBlocking {
        val perfil = app.perfilRepositorio.insertar(Perfil(nombre = "Uno"))
        val otro = app.perfilRepositorio.insertar(Perfil(nombre = "Dos"))
        val id = alta(perfil, fecha = "2027-01-15")
        assertEquals(id, app.medicamentoRepositorio.observarPorPerfil(perfil, id).first()!!.id)
        assertNull(app.medicamentoRepositorio.observarPorPerfil(otro, id).first())
        val tratamiento = app.tratamientoRepositorio.obtenerConHorarios(perfil).first().single()
        assertNull(tratamiento.tratamiento.fechaFin)
        assertEquals(2, tratamiento.horarios.size)
        assertEquals("1,3,5", tratamiento.horarios.first().diasSemana)
        assertEquals(12.5, app.inventarioRepositorio.buscarPorPerfilYMedicamento(perfil, id)!!.cantidadActual, 0.0)
        assertEquals("2027-01-15", app.renovacionRepositorio.obtenerPorPerfil(perfil).first().single().fechaPrevista)
        assertTrue(app.tratamientoRepositorio.obtenerPorPerfil(otro).first().isEmpty())
    }

    @Test fun falloAlFinalDelAltaRevierteTodasLasInserciones() = runBlocking {
        val perfil = app.perfilRepositorio.insertar(Perfil(nombre = "Uno"))
        base.openHelper.writableDatabase.execSQL("CREATE TRIGGER fallo_renovacion BEFORE INSERT ON Renovacion BEGIN SELECT RAISE(ABORT, 'Prueba'); END")
        try { alta(perfil, fecha = "2027-01-15"); fail("Debe fallar") } catch (_: SQLiteException) { }
        assertTrue(app.medicamentoRepositorio.obtenerTodos().first().isEmpty())
        assertTrue(app.inventarioRepositorio.obtenerPorPerfil(perfil).first().isEmpty())
        assertTrue(app.tratamientoRepositorio.obtenerPorPerfil(perfil).first().isEmpty())
        assertTrue(base.horarioDao().obtenerPorPerfil(perfil).first().isEmpty())
    }

    @Test fun altaInvalidaNoDejaMedicamentoNiInventario() = runBlocking {
        val perfil = app.perfilRepositorio.insertar(Perfil(nombre = "Uno"))
        rechazar { app.guardarMedicamento(perfil, Medicamento(nombre = "Prueba"), 4.0, 0.0, 1.0, "unidad", listOf("99:00"), setOf(1), null, false, null) }
        assertTrue(app.medicamentoRepositorio.obtenerTodos().first().isEmpty())
        assertTrue(app.inventarioRepositorio.obtenerPorPerfil(perfil).first().isEmpty())
    }

    @Test fun tomaReposicionRenovacionPersistenSinDuplicarse() = runBlocking {
        val perfil = app.perfilRepositorio.insertar(Perfil(nombre = "Uno"))
        val id = alta(perfil, fecha = "2027-01-15")
        val dia = LocalDate.now().with(java.time.temporal.TemporalAdjusters.nextOrSame(java.time.DayOfWeek.MONDAY)).toString()
        app.tomaRepositorio.generarParaPeriodo(perfil, dia, dia)
        val toma = app.tomaRepositorio.obtenerPorFecha(perfil, dia).first().first()
        app.tomaRepositorio.registrarToma(perfil, toma.id, LocalDate.now().toString(), "08:10")
        rechazar { app.tomaRepositorio.registrarToma(perfil, toma.id, LocalDate.now().toString(), "08:10") }
        app.inventarioRepositorio.incrementarCantidad(perfil, id, 3.0)
        val renovacion = app.renovacionRepositorio.obtenerPorPerfil(perfil).first().single()
        app.renovacionRepositorio.marcarComoCompletada(perfil, renovacion.id)
        base.close()
        base = Room.databaseBuilder(contexto, AppDatabase::class.java, nombreBase).build()
        app = AppRepositorio(base)
        assertEquals(15.0, app.inventarioRepositorio.buscarPorPerfilYMedicamento(perfil, id)!!.cantidadActual, 0.0)
        assertEquals("tomada", app.tomaRepositorio.buscarPorId(perfil, toma.id)!!.estado)
        assertTrue(app.renovacionRepositorio.buscarPorId(perfil, renovacion.id)!!.completada)
        assertEquals(0, app.tomaRepositorio.generarParaPeriodo(perfil, dia, dia))
    }

    @Test fun editarConTomasConservaPautaYDescuentosConcurrentes() = runBlocking {
        val perfil = app.perfilRepositorio.insertar(Perfil(nombre = "Uno"))
        val id = alta(perfil)
        val tratamiento = app.tratamientoRepositorio.obtenerPorPerfil(perfil).first().single()
        val dia = LocalDate.now().with(java.time.temporal.TemporalAdjusters.nextOrSame(java.time.DayOfWeek.MONDAY)).toString()
        app.tomaRepositorio.generarParaPeriodo(perfil, dia, dia)
        val toma = app.tomaRepositorio.obtenerPorFecha(perfil, dia).first().first()
        app.tomaRepositorio.registrarToma(perfil, toma.id, LocalDate.now().toString(), "08:10")
        val horarios = app.tratamientoRepositorio.obtenerHorarios(perfil, tratamiento.id).first()
        app.guardarMedicamento(perfil, app.medicamentoRepositorio.buscarPorId(id)!!.copy(nombre = "Editado"),
            12.5, 4.0, 0.5, "comprimido", listOf("08:00", "20:00"), setOf(1, 3, 5), null, false, "Notas nuevas",
            tratamiento.id, 12.5, true)
        assertEquals(12.0, app.inventarioRepositorio.buscarPorPerfilYMedicamento(perfil, id)!!.cantidadActual, 0.0)
        assertEquals(horarios, app.tratamientoRepositorio.obtenerHorarios(perfil, tratamiento.id).first())
        assertEquals("Notas nuevas", app.tratamientoRepositorio.buscarPorId(perfil, tratamiento.id)!!.instrucciones)
        rechazar { app.guardarMedicamento(perfil, app.medicamentoRepositorio.buscarPorId(id)!!, 12.0, 4.0,
            1.0, "comprimido", listOf("10:00"), setOf(2), null, false, null, tratamiento.id, 12.0) }
        assertEquals(horarios, app.tratamientoRepositorio.obtenerHorarios(perfil, tratamiento.id).first())
    }

    @Test fun editarSinTomasReemplazaHorariosAtomicos() = runBlocking {
        val perfil = app.perfilRepositorio.insertar(Perfil(nombre = "Uno"))
        val id = alta(perfil)
        val tratamiento = app.tratamientoRepositorio.obtenerPorPerfil(perfil).first().single()
        app.guardarMedicamento(perfil, app.medicamentoRepositorio.buscarPorId(id)!!, 12.5, 2.0,
            1.0, "comprimido", listOf("10:00"), setOf(2, 4), null, false, null, tratamiento.id, 12.5)
        val horario = app.tratamientoRepositorio.obtenerHorarios(perfil, tratamiento.id).first().single()
        assertEquals("10:00", horario.hora)
        assertEquals("2,4", horario.diasSemana)
        assertEquals(1.0, horario.cantidadPorToma, 0.0)
    }

    @Test fun edicionAjenaSeRechazaSinCambios() = runBlocking {
        val perfil = app.perfilRepositorio.insertar(Perfil(nombre = "Uno"))
        val otro = app.perfilRepositorio.insertar(Perfil(nombre = "Otro"))
        val id = alta(perfil)
        val medicamento = app.medicamentoRepositorio.buscarPorId(id)!!
        rechazar { app.guardarMedicamento(otro, medicamento.copy(nombre = "Ajeno"), 5.0, 0.0, 1.0,
            "comprimido", listOf("08:00"), setOf(1), null, false, null) }
        assertEquals(medicamento, app.medicamentoRepositorio.buscarPorId(id))
    }

    @Test fun dosisDecimalYTextoAmbiguo() {
        assertEquals(Triple(0.5, "comprimido", "10 mg"), interpretarDosis("0,5 comprimidos (10 mg)"))
        assertEquals(Triple(1.0, "cápsula", null), interpretarDosis("1 cápsula"))
        for (texto in listOf("según necesidad", "-1 comprimido", "0 ml", "1 o 2 comprimidos", "NaN ml")) {
            try { interpretarDosis(texto); fail("Debe rechazar $texto") } catch (_: IllegalArgumentException) { }
        }
    }

    private suspend fun rechazar(operacion: suspend () -> Unit) {
        try { operacion(); fail("Debe rechazar la operación") } catch (_: IllegalArgumentException) { }
    }
}
