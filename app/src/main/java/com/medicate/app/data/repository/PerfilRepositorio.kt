package com.medicate.app.data.repository

import com.medicate.app.data.local.dao.PerfilDao
import com.medicate.app.data.local.entity.Perfil
import kotlinx.coroutines.flow.Flow

class PerfilRepositorio(private val perfilDao: PerfilDao) {

    suspend fun insertar(perfil: Perfil): Long =
        perfilDao.insertar(validarPerfil(perfil))

    suspend fun actualizar(perfil: Perfil) {
        perfilDao.actualizar(validarPerfil(perfil))
    }

    suspend fun eliminar(perfil: Perfil) {
        perfilDao.eliminar(perfil)
    }

    suspend fun buscarPorId(id: Long): Perfil? = perfilDao.buscarPorId(id)

    fun obtenerTodos(): Flow<List<Perfil>> = perfilDao.obtenerTodos()

    private fun validarPerfil(perfil: Perfil): Perfil {
        val nombreLimpio = perfil.nombre.trim()
        require(nombreLimpio.isNotEmpty()) { "El nombre del perfil no puede estar vacío" }
        return perfil.copy(nombre = nombreLimpio)
    }
}
