package com.medicate.app.data.repository

import com.medicate.app.data.local.dao.MedicamentoDao
import com.medicate.app.data.local.entity.Medicamento
import kotlinx.coroutines.flow.Flow

class MedicamentoRepositorio(private val medicamentoDao: MedicamentoDao) {
    suspend fun insertar(medicamento: Medicamento): Long =
        medicamentoDao.insertar(validarMedicamento(medicamento))

    suspend fun actualizar(medicamento: Medicamento) {
        medicamentoDao.actualizar(validarMedicamento(medicamento))
    }

    suspend fun eliminar(medicamento: Medicamento) {
        medicamentoDao.eliminar(medicamento)
    }

    suspend fun buscarPorId(id: Long): Medicamento? = medicamentoDao.buscarPorId(id)

    fun obtenerTodos(): Flow<List<Medicamento>> = medicamentoDao.obtenerTodos()

    fun buscarPorNombre(nombre: String): Flow<List<Medicamento>> =
        medicamentoDao.buscarPorNombre(nombre)

    private fun validarMedicamento(medicamento: Medicamento): Medicamento {
        val nombreLimpio = medicamento.nombre.trim()
        require(nombreLimpio.isNotEmpty()) { "El nombre del medicamento no puede estar vacío" }
        return medicamento.copy(nombre = nombreLimpio)
    }

    fun observarPorPerfil(perfilId: Long, id: Long): Flow<Medicamento?> =
        medicamentoDao.observarPorPerfil(perfilId, id)

}
