package com.medicate.app.data.local.dao

import com.medicate.app.data.local.relation.InventarioConMedicamento

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.medicate.app.data.local.entity.Inventario
import kotlinx.coroutines.flow.Flow

@Dao
interface InventarioDao {

    // Inserta un registro de inventario y devuelve el ID generado.
    @Insert
    suspend fun insertar(inventario: Inventario): Long

    // Actualiza los datos de un registro de inventario.
    @Update
    suspend fun actualizar(inventario: Inventario)

    // Elimina un registro de inventario de la base de datos.
    @Delete
    suspend fun eliminar(inventario: Inventario)

    // Busca un registro de inventario por su ID.
    @Query("SELECT * FROM Inventario WHERE id = :id")
    suspend fun buscarPorId(id: Long): Inventario?

    // Obtiene los registros de inventario del perfil.
    @Query("SELECT * FROM Inventario WHERE perfilId = :perfilId ORDER BY id")
    fun obtenerPorPerfil(perfilId: Long): Flow<List<Inventario>>

    // Busca el stock del medicamento para el perfil.
    @Query(
        """
        SELECT * FROM Inventario
        WHERE perfilId = :perfilId AND medicamentoId = :medicamentoId
        """
    )
    suspend fun buscarPorPerfilYMedicamento(perfilId: Long, medicamentoId: Long): Inventario?

    // Obtiene los registros cuyo stock está en el mínimo o por debajo.
    @Query(
        """
        SELECT * FROM Inventario
        WHERE perfilId = :perfilId AND cantidadActual <= cantidadMinima
        ORDER BY cantidadActual, id
        """
    )
    fun obtenerConStockBajo(perfilId: Long): Flow<List<Inventario>>

    // Fija una cantidad disponible válida y devuelve las filas actualizadas.
    @Query(
        """
        UPDATE Inventario
        SET cantidadActual = :cantidad
        WHERE perfilId = :perfilId AND medicamentoId = :medicamentoId
          AND :cantidad BETWEEN 0.0 AND 1.7976931348623157e308
        """
    )
    suspend fun actualizarCantidad(perfilId: Long, medicamentoId: Long, cantidad: Double): Int

    // Suma unidades al stock si el resultado cabe en una cantidad válida.
    @Query(
        """
        UPDATE Inventario
        SET cantidadActual = cantidadActual + :cantidad
        WHERE perfilId = :perfilId AND medicamentoId = :medicamentoId
          AND :cantidad > 0.0 AND :cantidad <= 1.7976931348623157e308
          AND cantidadActual + :cantidad BETWEEN 0.0 AND 1.7976931348623157e308
        """
    )
    suspend fun incrementarCantidad(perfilId: Long, medicamentoId: Long, cantidad: Double): Int

    // Resta unidades al stock solo si hay cantidad suficiente.
    @Query(
        """
        UPDATE Inventario
        SET cantidadActual = cantidadActual - :cantidad
        WHERE perfilId = :perfilId AND medicamentoId = :medicamentoId
          AND :cantidad > 0.0 AND :cantidad <= 1.7976931348623157e308
          AND cantidadActual BETWEEN :cantidad AND 1.7976931348623157e308
        """
    )
    suspend fun descontarCantidad(perfilId: Long, medicamentoId: Long, cantidad: Double): Int
    @Query("SELECT Inventario.*, Medicamento.nombre AS nombreMedicamento FROM Inventario INNER JOIN Medicamento ON Inventario.medicamentoId = Medicamento.id WHERE Inventario.perfilId = :perfilId ORDER BY Inventario.id")
    fun obtenerConMedicamento(perfilId: Long): Flow<List<InventarioConMedicamento>>
}
