package com.medicate.app.data.repository

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.medicate.app.data.local.database.AppDatabase
import com.medicate.app.data.local.entity.Horario
import com.medicate.app.data.local.entity.Inventario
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
class InventarioRepositorioTest {
    private lateinit var base: AppDatabase
    private lateinit var inventario: InventarioRepositorio
    private lateinit var tomas: TomaRepositorio
    private var perfilId = 0L
    private var medicamentoId = 0L
    private var tomaId = 0L

    @Before
    fun preparar() = runBlocking {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        // Base temporal en memoria: nunca toca medicate.db.
        base = Room.inMemoryDatabaseBuilder(contexto, AppDatabase::class.java).build()
        inventario = InventarioRepositorio(base)
        tomas = TomaRepositorio(base)
        perfilId = base.perfilDao().insertar(Perfil(nombre = "Perfil ficticio"))
        medicamentoId = base.medicamentoDao().insertar(Medicamento(nombre = "Medicamento ficticio"))
        val tratamiento = Tratamiento(perfilId = perfilId, medicamentoId = medicamentoId,
            fechaInicio = "2026-12-01")
        val horario = Horario(tratamientoId = 0, hora = "08:00", diasSemana = "1,2,3,4,5,6,7",
            cantidadPorToma = 2.0, unidad = "comprimido")
        TratamientoRepositorio(base).crearConHorarios(tratamiento, listOf(horario))
        tomas.generarParaPeriodo(perfilId, "2026-12-01", "2026-12-01")
        tomaId = tomas.obtenerPorPerfil(perfilId).first().single().id
    }

    @After
    fun limpiar() {
        base.close()
    }

    private suspend fun crearStock(cantidad: Double = 10.0, unidad: String = "comprimido") {
        inventario.insertar(Inventario(perfilId = perfilId, medicamentoId = medicamentoId,
            cantidadActual = cantidad, cantidadMinima = 2.0, unidad = unidad))
    }

    private suspend fun stock(): Double =
        requireNotNull(inventario.buscarPorPerfilYMedicamento(perfilId, medicamentoId)).cantidadActual

    @Test
    fun reposicionCorreccionYStockBajo() = runBlocking {
        crearStock()
        inventario.incrementarCantidad(perfilId, medicamentoId, 5.0)
        assertEquals(15.0, stock(), 0.0)
        inventario.actualizarCantidad(perfilId, medicamentoId, 3.0)
        inventario.actualizarCantidadMinima(perfilId, medicamentoId, 3.0)
        assertEquals(1, inventario.obtenerConStockBajo(perfilId).first().size)
        inventario.descontarCantidad(perfilId, medicamentoId, 3.0)
        assertEquals(0.0, stock(), 0.0)
        rechazar { inventario.descontarCantidad(perfilId, medicamentoId, 1.0) }
        assertEquals(0.0, stock(), 0.0)
    }

    @Test
    fun rechazaCantidadesInvalidasYDuplicados() = runBlocking {
        rechazar { crearStock(-1.0) }
        rechazar { crearStock(Double.NaN) }
        rechazar { crearStock(unidad = " ") }
        crearStock()
        rechazar { crearStock() }
        rechazar { inventario.incrementarCantidad(perfilId, medicamentoId, Double.POSITIVE_INFINITY) }
        rechazar { inventario.actualizarCantidad(perfilId, medicamentoId, -1.0) }
        rechazar { inventario.descontarCantidad(perfilId, medicamentoId, 0.0) }
        rechazar { inventario.actualizarCantidadMinima(perfilId, medicamentoId, -1.0) }
        assertEquals(10.0, stock(), 0.0)
    }

    @Test
    fun registraTomaUnaSolaVez() = runBlocking {
        crearStock()
        tomas.registrarToma(perfilId, tomaId, "2026-12-01", "08:15")
        val toma = requireNotNull(tomas.buscarPorId(perfilId, tomaId))
        assertEquals("tomada", toma.estado)
        assertEquals("2026-12-01", toma.fechaReal)
        assertEquals("08:15", toma.horaReal)
        assertEquals(8.0, stock(), 0.0)
        rechazar { tomas.registrarToma(perfilId, tomaId, "2026-12-01", "08:15") }
        rechazar { tomas.omitirToma(perfilId, tomaId) }
        assertEquals(8.0, stock(), 0.0)
    }

    @Test
    fun stockInsuficienteRegistraSinDescontar() = runBlocking {
        crearStock(1.0)
        val resultado = tomas.registrarToma(perfilId, tomaId, "2026-12-01", "08:15")
        assertEquals(DiscrepanciaInventario.StockInsuficiente, resultado.discrepancia)
        assertEquals("tomada", tomas.buscarPorId(perfilId, tomaId)?.estado)
        assertEquals(1.0, stock(), 0.0)
    }

    @Test
    fun sinInventarioRegistraToma() = runBlocking {
        val resultado = tomas.registrarToma(perfilId, tomaId, "2026-12-01", "08:15")
        assertEquals(DiscrepanciaInventario.SinInventario, resultado.discrepancia)
        assertEquals("tomada", tomas.buscarPorId(perfilId, tomaId)?.estado)
    }

    @Test
    fun unidadesIncompatiblesRegistraSinDescontar() = runBlocking {
        crearStock(unidad = "ml")
        val resultado = tomas.registrarToma(perfilId, tomaId, "2026-12-01", "08:15")
        assertEquals(DiscrepanciaInventario.UnidadesIncompatibles, resultado.discrepancia)
        assertEquals("tomada", tomas.buscarPorId(perfilId, tomaId)?.estado)
        assertEquals(10.0, stock(), 0.0)
    }

    @Test
    fun omitirNoConsumeInventario() = runBlocking {
        crearStock()
        tomas.omitirToma(perfilId, tomaId)
        val toma = requireNotNull(tomas.buscarPorId(perfilId, tomaId))
        assertEquals("omitida", toma.estado)
        assertNull(toma.fechaReal)
        assertNull(toma.horaReal)
        rechazar { tomas.registrarToma(perfilId, tomaId, "2026-12-01", "08:15") }
        assertEquals(10.0, stock(), 0.0)
    }

    @Test
    fun respetaPerfilYValidaFechaYHora() = runBlocking {
        crearStock()
        val otroPerfil = base.perfilDao().insertar(Perfil(nombre = "Otro perfil"))
        inventario.insertar(Inventario(perfilId = otroPerfil, medicamentoId = medicamentoId,
            cantidadActual = 20.0, unidad = "comprimido"))
        rechazar { tomas.registrarToma(otroPerfil, tomaId, "2026-12-01", "08:15") }
        rechazar { tomas.omitirToma(otroPerfil, tomaId) }
        rechazar { tomas.registrarToma(perfilId, tomaId, "2026-02-30", "08:15") }
        rechazar { tomas.registrarToma(perfilId, tomaId, "2026-12-01", "25:00") }
        assertEquals("pendiente", tomas.buscarPorId(perfilId, tomaId)?.estado)
        assertEquals(10.0, stock(), 0.0)
        assertEquals(20.0, requireNotNull(inventario.buscarPorPerfilYMedicamento(
            otroPerfil, medicamentoId)).cantidadActual, 0.0)
    }

    @Test
    fun siFallaActualizarTomaSeRevierteElDescuento() = runBlocking {
        crearStock()
        val anterior = tomas.buscarPorId(perfilId, tomaId)
        // Provoca un fallo de escritura después de descontar el stock.
        base.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER prueba_fallo_toma BEFORE UPDATE ON Toma " +
                "BEGIN SELECT RAISE(ABORT, 'fallo de prueba'); END"
        )
        try {
            tomas.registrarToma(perfilId, tomaId, "2026-12-01", "08:15")
            fail("Se esperaba un error de SQLite")
        } catch (error: android.database.sqlite.SQLiteException) {
            assertEquals(anterior, tomas.buscarPorId(perfilId, tomaId))
            assertEquals(10.0, stock(), 0.0)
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
