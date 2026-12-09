package com.medicate.app.data.local.dao

import androidx.room.Transaction
import com.medicate.app.data.local.relation.TratamientoConHorarios
import com.medicate.app.data.local.relation.TratamientoConMedicamento

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.medicate.app.data.local.entity.Tratamiento
import kotlinx.coroutines.flow.Flow

@Dao
interface TratamientoDao {

    @Query("SELECT * FROM Tratamiento WHERE perfilId = :perfilId AND activo = 1 ORDER BY id")
    suspend fun obtenerActivosParaGenerar(perfilId: Long): List<Tratamiento>


    // Inserta un tratamiento y devuelve el ID generado.
    @Insert
    suspend fun insertar(tratamiento: Tratamiento): Long

    // Actualiza los datos de un tratamiento.
    @Update
    suspend fun actualizar(tratamiento: Tratamiento)

    // Elimina un tratamiento de la base de datos.
    @Delete
    suspend fun eliminar(tratamiento: Tratamiento)

    // Busca un tratamiento por su ID.
    @Query("SELECT * FROM Tratamiento WHERE id = :id")
    suspend fun buscarPorId(id: Long): Tratamiento?

    // Obtiene los tratamientos del perfil.
    @Query(
        """
        SELECT * FROM Tratamiento
        WHERE perfilId = :perfilId
        ORDER BY fechaInicio, id
        """
    )
    fun obtenerPorPerfil(perfilId: Long): Flow<List<Tratamiento>>

    // Obtiene los tratamientos activos del perfil.
    @Query(
        """
        SELECT * FROM Tratamiento
        WHERE perfilId = :perfilId AND activo = 1
        ORDER BY fechaInicio, id
        """
    )
    fun obtenerActivos(perfilId: Long): Flow<List<Tratamiento>>

    // Obtiene los tratamientos inactivos del perfil.
    @Query(
        """
        SELECT * FROM Tratamiento
        WHERE perfilId = :perfilId AND activo = 0
        ORDER BY fechaInicio, id
        """
    )
    fun obtenerInactivos(perfilId: Long): Flow<List<Tratamiento>>

    // Obtiene los tratamientos asociados al medicamento.
    @Query(
        """
        SELECT * FROM Tratamiento
        WHERE medicamentoId = :medicamentoId
        ORDER BY fechaInicio, id
        """
    )
    fun obtenerPorMedicamento(medicamentoId: Long): Flow<List<Tratamiento>>
    @Transaction
    @Query("SELECT Tratamiento.*, Medicamento.nombre AS nombreMedicamento FROM Tratamiento INNER JOIN Medicamento ON Tratamiento.medicamentoId = Medicamento.id WHERE Tratamiento.perfilId = :perfilId ORDER BY Tratamiento.id")
    fun obtenerConMedicamento(perfilId: Long): Flow<List<TratamientoConMedicamento>>
    @Transaction
    @Query("SELECT * FROM Tratamiento WHERE perfilId = :perfilId ORDER BY fechaInicio, id")
    fun obtenerConHorarios(perfilId: Long): Flow<List<TratamientoConHorarios>>

    // Limita la búsqueda al perfil seleccionado.
    @Query("SELECT * FROM Tratamiento WHERE id = :id AND perfilId = :perfilId")
    suspend fun buscarPorIdYPerfil(perfilId: Long, id: Long): Tratamiento?
}
