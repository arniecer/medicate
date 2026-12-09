package com.medicate.app.data.repository

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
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
class TratamientoRepositorioTest {
    private val nombreBase = "medicate-tratamientos-prueba.db"
    private lateinit var contexto: Context
    private lateinit var base: AppDatabase
    private lateinit var repositorio: TratamientoRepositorio
    private lateinit var medicamentos: MedicamentoRepositorio
    private lateinit var tratamiento: Tratamiento

    @Before
    fun preparar() = runBlocking {
        contexto = InstrumentationRegistry.getInstrumentation().targetContext
        contexto.deleteDatabase(nombreBase)
        base = Room.databaseBuilder(contexto, AppDatabase::class.java, nombreBase).build()
        repositorio = TratamientoRepositorio(base)
        medicamentos = MedicamentoRepositorio(base.medicamentoDao())
        val perfilId = base.perfilDao().insertar(Perfil(nombre = "Perfil ficticio"))
        val medicamentoId = medicamentos.insertar(Medicamento(nombre = "Medicamento ficticio"))
        tratamiento = Tratamiento(perfilId = perfilId, medicamentoId = medicamentoId,
            fechaInicio = "2026-12-02")
    }

    @After
    fun limpiar() {
        try {
            base.close()
        } finally {
            contexto.deleteDatabase(nombreBase)
        }
    }

    private fun horario(hora: String = "08:00") = Horario(
        id = 999, tratamientoId = 999, hora = hora, diasSemana = "1,3,7",
        cantidadPorToma = 1.0, unidad = "comprimido"
    )

    @Test
    fun guardaDosHorariosConElIdGenerado() = runBlocking {
        val id = repositorio.crearConHorarios(tratamiento, listOf(horario(), horario("20:00")))
        assertTrue(id > 0)
        assertEquals(tratamiento.copy(id = id), repositorio.buscarPorId(tratamiento.perfilId, id))
        val horarios = repositorio.obtenerHorarios(tratamiento.perfilId, id).first()
        assertEquals(2, horarios.size)
        assertEquals(listOf("08:00", "20:00"), horarios.map { it.hora })
        assertTrue(horarios.all { it.tratamientoId == id && it.id > 0 && it.id != 999L })
        assertEquals(2, horarios.map { it.id }.toSet().size)
    }

    @Test
    fun rechazaTratamientosInvalidos() = runBlocking {
        val invalidos = listOf(
            tratamiento.copy(id = 1), tratamiento.copy(fechaInicio = "2026-02-30"),
            tratamiento.copy(fechaInicio = "2026-2-03"),
            tratamiento.copy(fechaFin = "2026-12-01"),
            tratamiento.copy(fechaFin = "incorrecta"),
            tratamiento.copy(perfilId = 999), tratamiento.copy(medicamentoId = 999)
        )
        for (invalido in invalidos) {
            rechazar { repositorio.crearConHorarios(invalido, listOf(horario())) }
        }
        rechazar { repositorio.crearConHorarios(tratamiento, emptyList()) }
        comprobarTablasVacias()
    }

    @Test
    fun rechazaHorariosInvalidos() = runBlocking {
        val invalidos = listOf("24:00", "12:60", "8:00", "08:00:00").map {
            horario().copy(hora = it)
        } + listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY).map {
            horario().copy(cantidadPorToma = it)
        } + listOf("", "0", "8", "1,1", "1, 2", "1,").map {
            horario().copy(diasSemana = it)
        } + horario().copy(unidad = "   ")
        for (invalido in invalidos) {
            rechazar { repositorio.crearConHorarios(tratamiento, listOf(horario(), invalido)) }
        }
        comprobarTablasVacias()
    }

    @Test
    fun separaConsultasPorPerfilYEstado() = runBlocking {
        val otroPerfil = base.perfilDao().insertar(Perfil(nombre = "Otro perfil"))
        val primero = repositorio.crearConHorarios(tratamiento, listOf(horario()))
        val inactivo = repositorio.crearConHorarios(tratamiento.copy(activo = false), listOf(horario()))
        val segundo = repositorio.crearConHorarios(tratamiento.copy(perfilId = otroPerfil), listOf(horario()))
        assertEquals(listOf(primero, inactivo), repositorio.obtenerPorPerfil(tratamiento.perfilId).first().map { it.id })
        assertEquals(listOf(primero), repositorio.obtenerActivos(tratamiento.perfilId).first().map { it.id })
        assertEquals(listOf(segundo), repositorio.obtenerPorPerfil(otroPerfil).first().map { it.id })
        assertEquals(listOf(segundo), repositorio.obtenerActivos(otroPerfil).first().map { it.id })
    }

    @Test
    fun falloDelSegundoHorarioDeshaceTodaLaOperacion() = runBlocking {
        // Este disparador solo existe en el archivo de pruebas.
        base.openHelper.writableDatabase.execSQL("""
            CREATE TRIGGER fallar_segundo_horario BEFORE INSERT ON Horario
            WHEN NEW.hora = '20:00'
            BEGIN SELECT RAISE(ABORT, 'Fallo de prueba'); END
        """.trimIndent())
        try {
            repositorio.crearConHorarios(tratamiento, listOf(horario(), horario("20:00")))
            fail("Se esperaba un error de inserción")
        } catch (error: SQLiteConstraintException) {
            comprobarTablasVacias()
        }
    }

    @Test
    fun medicamentoValidaNombreYConservaId() = runBlocking {
        val id = medicamentos.insertar(Medicamento(nombre = "  Ejemplo  "))
        assertEquals("Ejemplo", medicamentos.buscarPorId(id)?.nombre)
        medicamentos.actualizar(Medicamento(id = id, nombre = "  Nuevo  "))
        assertEquals(Medicamento(id = id, nombre = "Nuevo"), medicamentos.buscarPorId(id))
        val repetido = medicamentos.insertar(Medicamento(nombre = "Nuevo"))
        assertTrue(repetido != id)
        assertEquals(2, medicamentos.buscarPorNombre("nuevo").first().size)
        assertEquals(3, medicamentos.obtenerTodos().first().size)
        for (nombre in listOf("", "   ")) {
            rechazar { medicamentos.insertar(Medicamento(nombre = nombre)) }
            rechazar { medicamentos.actualizar(Medicamento(id = id, nombre = nombre)) }
        }
        assertEquals("Nuevo", medicamentos.buscarPorId(id)?.nombre)
        medicamentos.eliminar(Medicamento(id = repetido, nombre = "Nuevo"))
        assertNull(medicamentos.buscarPorId(repetido))
    }

    @Test
    fun noBorraMedicamentoConTratamientos() = runBlocking {
        val id = repositorio.crearConHorarios(tratamiento, listOf(horario()))
        val medicamento = medicamentos.buscarPorId(tratamiento.medicamentoId)!!
        try {
            medicamentos.eliminar(medicamento)
            fail("Se esperaba un error de clave foránea")
        } catch (error: SQLiteConstraintException) {
            assertEquals(medicamento, medicamentos.buscarPorId(medicamento.id))
            assertNotNull(repositorio.buscarPorId(tratamiento.perfilId, id))
        }
    }

    private fun comprobarTablasVacias() {
        for (tabla in listOf("Tratamiento", "Horario")) {
            base.openHelper.readableDatabase.query("SELECT COUNT(*) FROM $tabla").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(0, cursor.getInt(0))
            }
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
