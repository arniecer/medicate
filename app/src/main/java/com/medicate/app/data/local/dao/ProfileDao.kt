package com.medicate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.medicate.app.data.local.entity.Perfil
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Insert
    suspend fun insert(perfil: Perfil): Long

    @Update
    suspend fun update(perfil: Perfil)

    @Delete
    suspend fun delete(perfil: Perfil)

    @Query("SELECT * FROM Perfil ORDER BY nombre")
    fun observeAll(): Flow<List<Perfil>>

    @Query("SELECT * FROM Perfil WHERE id = :id")
    suspend fun findById(id: Long): Perfil?
}
