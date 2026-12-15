package com.medicate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.medicate.app.data.local.entity.Horario
import kotlinx.coroutines.flow.Flow

@Dao
interface HorarioDao {

    @Query("SELECT * FROM Horario WHERE tratamientoId = :tratamientoId AND activo = 1 ORDER BY id")
    suspend fun obtenerActivosParaGenerar(tratamientoId: Long): List<Horario>


    // Inserta un horario y devuelve el ID generado.
    @Insert
    suspend fun insertar(horario: Horario): Long

    // Actualiza los datos de un horario.
    @Update
    suspend fun actualizar(horario: Horario)

    // Elimina un horario de la base de datos.
    @Delete
    suspend fun eliminar(horario: Horario)

    // Busca un horario por su ID.
    @Query("SELECT * FROM Horario WHERE id = :id")
    suspend fun buscarPorId(id: Long): Horario?

    // Obtiene los horarios del tratamiento ordenados por hora.
    @Query(
        """
        SELECT * FROM Horario
        WHERE tratamientoId = :tratamientoId
        ORDER BY hora, id
        """
    )
    fun obtenerPorTratamiento(tratamientoId: Long): Flow<List<Horario>>

    // Obtiene los horarios de todos los tratamientos del perfil.
    @Query(
        """
        SELECT Horario.* FROM Horario
        INNER JOIN Tratamiento ON Horario.tratamientoId = Tratamiento.id
        WHERE Tratamiento.perfilId = :perfilId
        ORDER BY Horario.hora, Horario.id
        """
    )
    fun obtenerPorPerfil(perfilId: Long): Flow<List<Horario>>

    // Evita consultar horarios de un tratamiento de otro perfil.
    @Query("""
        SELECT Horario.* FROM Horario
        INNER JOIN Tratamiento ON Horario.tratamientoId = Tratamiento.id
        WHERE Horario.tratamientoId = :tratamientoId AND Tratamiento.perfilId = :perfilId
        ORDER BY Horario.hora, Horario.id
    """)
    fun obtenerPorTratamientoYPerfil(perfilId: Long, tratamientoId: Long): Flow<List<Horario>>

    // Solo se usa antes de que el tratamiento tenga tomas.
    @Query("DELETE FROM Horario WHERE tratamientoId = :tratamientoId")
    suspend fun eliminarPorTratamiento(tratamientoId: Long)

}
