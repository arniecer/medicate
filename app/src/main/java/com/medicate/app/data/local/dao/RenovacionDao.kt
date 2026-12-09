package com.medicate.app.data.local.dao

import com.medicate.app.data.local.relation.RenovacionConMedicamento

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.medicate.app.data.local.entity.Renovacion
import kotlinx.coroutines.flow.Flow

@Dao
interface RenovacionDao {

    // Inserta una renovación y devuelve el ID generado.
    @Insert
    suspend fun insertar(renovacion: Renovacion): Long

    // Actualiza los datos de una renovación.
    @Update
    suspend fun actualizar(renovacion: Renovacion)

    // Elimina una renovación de la base de datos.
    @Delete
    suspend fun eliminar(renovacion: Renovacion)

    // Busca una renovación por su ID.
    @Query("SELECT * FROM Renovacion WHERE id = :id")
    suspend fun buscarPorId(id: Long): Renovacion?

    // Obtiene las renovaciones del tratamiento.
    @Query(
        """
        SELECT * FROM Renovacion
        WHERE tratamientoId = :tratamientoId
        ORDER BY fechaPrevista, id
        """
    )
    fun obtenerPorTratamiento(tratamientoId: Long): Flow<List<Renovacion>>

    // Obtiene todas las renovaciones del perfil.
    @Query(
        """
        SELECT Renovacion.* FROM Renovacion
        INNER JOIN Tratamiento ON Renovacion.tratamientoId = Tratamiento.id
        WHERE Tratamiento.perfilId = :perfilId
        ORDER BY Renovacion.fechaPrevista, Renovacion.id
        """
    )
    fun obtenerPorPerfil(perfilId: Long): Flow<List<Renovacion>>

    // Obtiene las renovaciones pendientes del perfil.
    @Query(
        """
        SELECT Renovacion.* FROM Renovacion
        INNER JOIN Tratamiento ON Renovacion.tratamientoId = Tratamiento.id
        WHERE Tratamiento.perfilId = :perfilId
          AND Renovacion.completada = 0
        ORDER BY Renovacion.fechaPrevista, Renovacion.id
        """
    )
    fun obtenerPendientes(perfilId: Long): Flow<List<Renovacion>>

    // Obtiene las renovaciones completadas del perfil.
    @Query(
        """
        SELECT Renovacion.* FROM Renovacion
        INNER JOIN Tratamiento ON Renovacion.tratamientoId = Tratamiento.id
        WHERE Tratamiento.perfilId = :perfilId
          AND Renovacion.completada = 1
        ORDER BY Renovacion.fechaPrevista, Renovacion.id
        """
    )
    fun obtenerCompletadas(perfilId: Long): Flow<List<Renovacion>>

    // Obtiene las renovaciones del perfil entre dos fechas previstas, ambas incluidas.
    @Query(
        """
        SELECT Renovacion.* FROM Renovacion
        INNER JOIN Tratamiento ON Renovacion.tratamientoId = Tratamiento.id
        WHERE Tratamiento.perfilId = :perfilId
          AND Renovacion.fechaPrevista BETWEEN :desde AND :hasta
        ORDER BY Renovacion.fechaPrevista, Renovacion.id
        """
    )
    fun obtenerEntreFechas(perfilId: Long, desde: String, hasta: String): Flow<List<Renovacion>>

    // Marca la renovación como completada y devuelve las filas actualizadas.
    @Query("UPDATE Renovacion SET completada = 1 WHERE id = :id")
    suspend fun marcarComoCompletada(id: Long): Int
    @Query("SELECT Renovacion.*, Medicamento.nombre AS nombreMedicamento FROM Renovacion INNER JOIN Tratamiento ON Renovacion.tratamientoId = Tratamiento.id INNER JOIN Medicamento ON Tratamiento.medicamentoId = Medicamento.id WHERE Tratamiento.perfilId = :perfilId ORDER BY Renovacion.id")
    fun obtenerConMedicamento(perfilId: Long): Flow<List<RenovacionConMedicamento>>
}
