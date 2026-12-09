package com.medicate.app.data.repository

import com.medicate.app.data.local.relation.InventarioConMedicamento

import androidx.room.withTransaction
import com.medicate.app.data.local.database.AppDatabase
import com.medicate.app.data.local.entity.Inventario
import kotlinx.coroutines.flow.Flow

class InventarioRepositorio(private val baseDeDatos: AppDatabase) {
    private val inventarioDao = baseDeDatos.inventarioDao()

    // Registra el stock inicial de un medicamento para un perfil.
    suspend fun insertar(inventario: Inventario): Long {
        require(inventario.id == 0L) { "El inventario debe ser nuevo" }
        validarCantidad(inventario.cantidadActual)
        validarCantidad(inventario.cantidadMinima)
        val unidad = inventario.unidad.trim()
        require(unidad.isNotEmpty()) { "La unidad no puede estar vacía" }

        return baseDeDatos.withTransaction {
            require(baseDeDatos.perfilDao().buscarPorId(inventario.perfilId) != null) {
                "El perfil no existe"
            }
            require(baseDeDatos.medicamentoDao().buscarPorId(inventario.medicamentoId) != null) {
                "El medicamento no existe"
            }
            require(inventarioDao.buscarPorPerfilYMedicamento(
                inventario.perfilId, inventario.medicamentoId
            ) == null) { "El medicamento ya tiene inventario para este perfil" }

            inventarioDao.insertar(inventario.copy(unidad = unidad))
        }
    }

    // Devuelve el inventario del perfil y observa sus cambios.
    fun obtenerPorPerfil(perfilId: Long): Flow<List<Inventario>> =
        inventarioDao.obtenerPorPerfil(perfilId)

    // Devuelve los medicamentos que han llegado al stock mínimo.
    fun obtenerConStockBajo(perfilId: Long): Flow<List<Inventario>> =
        inventarioDao.obtenerConStockBajo(perfilId)

    // Busca el inventario de un medicamento concreto del perfil.
    suspend fun buscarPorPerfilYMedicamento(perfilId: Long, medicamentoId: Long): Inventario? =
        inventarioDao.buscarPorPerfilYMedicamento(perfilId, medicamentoId)

    // Corrige el stock cuando se comprueba la cantidad real disponible.
    suspend fun actualizarCantidad(perfilId: Long, medicamentoId: Long, cantidad: Double) {
        validarCantidad(cantidad)
        require(inventarioDao.actualizarCantidad(perfilId, medicamentoId, cantidad) == 1) {
            "No existe el inventario del medicamento para este perfil"
        }
    }

    // Añade unidades cuando se repone un medicamento.
    suspend fun incrementarCantidad(perfilId: Long, medicamentoId: Long, cantidad: Double) {
        validarCantidadPositiva(cantidad)
        require(inventarioDao.incrementarCantidad(perfilId, medicamentoId, cantidad) == 1) {
            "No se ha podido incrementar el inventario"
        }
    }

    // Descuenta unidades sin permitir un stock negativo.
    suspend fun descontarCantidad(perfilId: Long, medicamentoId: Long, cantidad: Double) {
        validarCantidadPositiva(cantidad)
        require(inventarioDao.descontarCantidad(perfilId, medicamentoId, cantidad) == 1) {
            "El inventario no existe o no tiene stock suficiente"
        }
    }

    // Actualiza el aviso de stock mínimo sin cambiar el stock actual ni la unidad.
    suspend fun actualizarCantidadMinima(perfilId: Long, medicamentoId: Long, cantidad: Double) {
        validarCantidad(cantidad)
        baseDeDatos.withTransaction {
            val inventario = requireNotNull(
                inventarioDao.buscarPorPerfilYMedicamento(perfilId, medicamentoId)
            ) { "El inventario no existe" }
            inventarioDao.actualizar(inventario.copy(cantidadMinima = cantidad))
        }
    }

    private fun validarCantidad(cantidad: Double) {
        require(cantidad.isFinite() && cantidad >= 0.0) {
            "La cantidad debe ser finita y no negativa"
        }
    }

    private fun validarCantidadPositiva(cantidad: Double) {
        require(cantidad.isFinite() && cantidad > 0.0) {
            "La cantidad debe ser finita y mayor que cero"
        }
    }
    fun obtenerConMedicamento(perfilId: Long): Flow<List<InventarioConMedicamento>> =
        baseDeDatos.inventarioDao().obtenerConMedicamento(perfilId)
}
