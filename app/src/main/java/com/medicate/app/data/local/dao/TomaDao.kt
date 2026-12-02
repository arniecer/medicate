package com.medicate.app.data.local.dao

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
}
