package com.medicate.app.data.local.dao

import com.medicate.app.data.local.relation.TomaConMedicamento

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.OnConflictStrategy
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.medicate.app.data.local.entity.Toma
import kotlinx.coroutines.flow.Flow

@Dao
interface TomaDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertarSiNoExiste(toma: Toma): Long


    // Inserta una toma y devuelve el ID generado.
    @Insert
    suspend fun insertar(toma: Toma): Long

    // Actualiza los datos de una toma.
    @Update
    suspend fun actualizar(toma: Toma)

    // Elimina una toma de la base de datos.
    @Delete
    suspend fun eliminar(toma: Toma)

    // Busca una toma por su ID.
    @Query("SELECT * FROM Toma WHERE id = :id")
    suspend fun buscarPorId(id: Long): Toma?

    // Obtiene las tomas de los horarios del tratamiento.
    @Query(
        """
        SELECT Toma.* FROM Toma
        INNER JOIN Horario ON Toma.horarioId = Horario.id
        WHERE Horario.tratamientoId = :tratamientoId
        ORDER BY Toma.fechaProgramada, Toma.horaProgramada, Toma.id
        """
    )
    fun obtenerPorTratamiento(tratamientoId: Long): Flow<List<Toma>>

    // Obtiene las tomas del perfil.
    @Query(
        """
        SELECT Toma.* FROM Toma
        INNER JOIN Horario ON Toma.horarioId = Horario.id
        INNER JOIN Tratamiento ON Horario.tratamientoId = Tratamiento.id
        WHERE Tratamiento.perfilId = :perfilId
        ORDER BY Toma.fechaProgramada, Toma.horaProgramada, Toma.id
        """
    )
    fun obtenerPorPerfil(perfilId: Long): Flow<List<Toma>>

    // Obtiene las tomas programadas para una fecha del perfil.
    @Query(
        """
        SELECT Toma.* FROM Toma
        INNER JOIN Horario ON Toma.horarioId = Horario.id
        INNER JOIN Tratamiento ON Horario.tratamientoId = Tratamiento.id
        WHERE Tratamiento.perfilId = :perfilId
          AND Toma.fechaProgramada = :fecha
        ORDER BY Toma.fechaProgramada, Toma.horaProgramada, Toma.id
        """
    )
    fun obtenerPorFecha(perfilId: Long, fecha: String): Flow<List<Toma>>

    // Obtiene las tomas pendientes del perfil.
    @Query(
        """
        SELECT Toma.* FROM Toma
        INNER JOIN Horario ON Toma.horarioId = Horario.id
        INNER JOIN Tratamiento ON Horario.tratamientoId = Tratamiento.id
        WHERE Tratamiento.perfilId = :perfilId
          AND Toma.estado = 'pendiente'
        ORDER BY Toma.fechaProgramada, Toma.horaProgramada, Toma.id
        """
    )
    fun obtenerPendientes(perfilId: Long): Flow<List<Toma>>

    // Obtiene las tomas registradas como tomadas en el perfil.
    @Query(
        """
        SELECT Toma.* FROM Toma
        INNER JOIN Horario ON Toma.horarioId = Horario.id
        INNER JOIN Tratamiento ON Horario.tratamientoId = Tratamiento.id
        WHERE Tratamiento.perfilId = :perfilId
          AND Toma.estado = 'tomada'
        ORDER BY Toma.fechaProgramada, Toma.horaProgramada, Toma.id
        """
    )
    fun obtenerRealizadas(perfilId: Long): Flow<List<Toma>>

    // Obtiene las tomas tomadas u omitidas, con las más recientes primero.
    @Query(
        """
        SELECT Toma.* FROM Toma
        INNER JOIN Horario ON Toma.horarioId = Horario.id
        INNER JOIN Tratamiento ON Horario.tratamientoId = Tratamiento.id
        WHERE Tratamiento.perfilId = :perfilId
          AND Toma.estado IN ('tomada', 'omitida')
        ORDER BY Toma.fechaProgramada DESC, Toma.horaProgramada DESC, Toma.id DESC
        """
    )
    fun obtenerHistorial(perfilId: Long): Flow<List<Toma>>

    // Obtiene las tomas del perfil entre dos fechas programadas, ambas incluidas.
    @Query(
        """
        SELECT Toma.* FROM Toma
        INNER JOIN Horario ON Toma.horarioId = Horario.id
        INNER JOIN Tratamiento ON Horario.tratamientoId = Tratamiento.id
        WHERE Tratamiento.perfilId = :perfilId
          AND Toma.fechaProgramada BETWEEN :desde AND :hasta
        ORDER BY Toma.fechaProgramada, Toma.horaProgramada, Toma.id
        """
    )
    fun obtenerEntreFechas(perfilId: Long, desde: String, hasta: String): Flow<List<Toma>>
    @Query("SELECT Toma.*, Medicamento.nombre AS nombreMedicamento FROM Toma INNER JOIN Horario ON Toma.horarioId = Horario.id INNER JOIN Tratamiento ON Horario.tratamientoId = Tratamiento.id INNER JOIN Medicamento ON Tratamiento.medicamentoId = Medicamento.id WHERE Tratamiento.perfilId = :perfilId ORDER BY Toma.id")
    fun obtenerConMedicamento(perfilId: Long): Flow<List<TomaConMedicamento>>
    @Query("DELETE FROM Toma WHERE horarioId IN (SELECT id FROM Horario WHERE tratamientoId = :tratamientoId) AND estado = 'pendiente' AND (fechaProgramada > :fecha OR (fechaProgramada = :fecha AND horaProgramada > :hora))")
    suspend fun eliminarPendientesFuturas(tratamientoId: Long, fecha: String, hora: String): Int
    @Query("SELECT COUNT(*) FROM Toma INNER JOIN Horario ON Toma.horarioId = Horario.id WHERE Horario.tratamientoId = :tratamientoId")
    suspend fun contarPorTratamiento(tratamientoId: Long): Int

    @Query("DELETE FROM Toma WHERE horarioId = :horarioId AND estado = 'pendiente' AND (fechaProgramada > :fecha OR (fechaProgramada = :fecha AND horaProgramada > :hora))")
    suspend fun eliminarPendientesDeHorario(horarioId: Long, fecha: String, hora: String): Int
    @Query("SELECT Toma.*, Medicamento.nombre AS nombreMedicamento FROM Toma INNER JOIN Horario ON Toma.horarioId = Horario.id INNER JOIN Tratamiento ON Horario.tratamientoId = Tratamiento.id INNER JOIN Medicamento ON Tratamiento.medicamentoId = Medicamento.id WHERE Tratamiento.perfilId = :perfilId AND Toma.fechaProgramada = :fecha ORDER BY Toma.horaProgramada, Toma.id")
    fun obtenerDelDiaConMedicamento(perfilId: Long, fecha: String): Flow<List<TomaConMedicamento>>
    @Query("SELECT Toma.*, Medicamento.nombre AS nombreMedicamento FROM Toma INNER JOIN Horario ON Toma.horarioId = Horario.id INNER JOIN Tratamiento ON Horario.tratamientoId = Tratamiento.id INNER JOIN Medicamento ON Tratamiento.medicamentoId = Medicamento.id WHERE Tratamiento.perfilId = :perfilId AND Toma.estado IN ('tomada', 'omitida') ORDER BY Toma.fechaProgramada DESC, Toma.horaProgramada DESC")
    fun obtenerHistorialConMedicamento(perfilId: Long): Flow<List<TomaConMedicamento>>

    // La propiedad de una toma se obtiene a través de su tratamiento.
    @Query("""
        SELECT Toma.* FROM Toma
        INNER JOIN Horario ON Toma.horarioId = Horario.id
        INNER JOIN Tratamiento ON Horario.tratamientoId = Tratamiento.id
        WHERE Toma.id = :id AND Tratamiento.perfilId = :perfilId
    """)
    suspend fun buscarPorIdYPerfil(perfilId: Long, id: Long): Toma?
}
