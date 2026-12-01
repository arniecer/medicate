package com.medicate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.medicate.app.data.local.entity.Perfil
import kotlinx.coroutines.flow.Flow

@Dao
interface PerfilDao {

    // Inserta un perfil y devuelve el ID generado.
    @Insert
    suspend fun insertar(perfil: Perfil): Long

    // Actualiza los datos de un perfil.
    @Update
    suspend fun actualizar(perfil: Perfil)

    // Elimina un perfil de la base de datos.
    @Delete
    suspend fun eliminar(perfil: Perfil)

    // Busca un perfil por su ID.
    @Query("SELECT * FROM Perfil WHERE id = :id")
    suspend fun buscarPorId(id: Long): Perfil?

    // Obtiene todos los perfiles ordenados por nombre.
    @Query("SELECT * FROM Perfil ORDER BY nombre, id")
    fun obtenerTodos(): Flow<List<Perfil>>
}
