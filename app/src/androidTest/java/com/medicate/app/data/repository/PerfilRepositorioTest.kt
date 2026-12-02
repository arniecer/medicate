package com.medicate.app.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.medicate.app.data.local.database.AppDatabase
import com.medicate.app.data.local.entity.Perfil
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PerfilRepositorioTest {
    private val nombreBaseDeDatos = "medicate-perfiles-prueba.db"
    private lateinit var contexto: Context
    private var baseDeDatos: AppDatabase? = null
    private lateinit var repositorio: PerfilRepositorio

    @Before
    fun preparar() {
        contexto = InstrumentationRegistry.getInstrumentation().targetContext
        contexto.deleteDatabase(nombreBaseDeDatos)
        abrirBaseDeDatos()
    }

    private fun abrirBaseDeDatos() {
        val nuevaBase = Room.databaseBuilder(
            contexto.applicationContext,
            AppDatabase::class.java,
            nombreBaseDeDatos
        ).build()
        baseDeDatos = nuevaBase
        repositorio = PerfilRepositorio(nuevaBase.perfilDao())
    }

    @After
    fun limpiar() {
        try {
            baseDeDatos?.close()
        } finally {
            contexto.deleteDatabase(nombreBaseDeDatos)
        }
    }

    @Test
    fun perfilPersisteTrasReabrirBaseDeDatos() = runBlocking {
        val id = repositorio.insertar(Perfil(nombre = "  Perfil ficticio  "))
        assertTrue(id > 0)
        val esperado = Perfil(id = id, nombre = "Perfil ficticio")
        assertEquals(esperado, repositorio.buscarPorId(id))

        baseDeDatos?.close()
        abrirBaseDeDatos()

        assertEquals(esperado, repositorio.buscarPorId(id))
    }

    @Test
    fun actualizarConservaIdYRecortaNombre() = runBlocking {
        val id = repositorio.insertar(Perfil(nombre = "Inicial"))
        repositorio.actualizar(Perfil(id = id, nombre = "  Actualizado  "))
        assertEquals(Perfil(id = id, nombre = "Actualizado"), repositorio.buscarPorId(id))
    }

    @Test
    fun rechazaNombresVaciosAlInsertarYActualizar() = runBlocking {
        val id = repositorio.insertar(Perfil(nombre = "Original"))
        for (nombre in listOf("", "   ")) {
            comprobarNombreRechazado { repositorio.insertar(Perfil(nombre = nombre)) }
            comprobarNombreRechazado {
                repositorio.actualizar(Perfil(id = id, nombre = nombre))
            }
            assertEquals(Perfil(id = id, nombre = "Original"), repositorio.buscarPorId(id))
        }
    }

    private suspend fun comprobarNombreRechazado(operacion: suspend () -> Unit) {
        try {
            operacion()
            fail("Se esperaba rechazar el nombre vacío")
        } catch (error: IllegalArgumentException) {
            assertEquals("El nombre del perfil no puede estar vacío", error.message)
        }
    }
}
