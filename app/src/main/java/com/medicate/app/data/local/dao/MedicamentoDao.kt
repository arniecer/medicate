package com.medicate.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.medicate.app.data.local.entity.Medicamento
import kotlinx.coroutines.flow.Flow

@Dao
interface MedicamentoDao {

    // Inserta un medicamento y devuelve el ID generado.
    @Insert
    suspend fun insertar(medicamento: Medicamento): Long

    // Actualiza los datos de un medicamento.
    @Update
    suspend fun actualizar(medicamento: Medicamento)

    // Elimina un medicamento de la base de datos.
    @Delete
    suspend fun eliminar(medicamento: Medicamento)

    // Busca un medicamento por su ID.
    @Query("SELECT * FROM Medicamento WHERE id = :id")
    suspend fun buscarPorId(id: Long): Medicamento?

    // Obtiene todos los medicamentos ordenados por nombre.
    @Query("SELECT * FROM Medicamento ORDER BY nombre, id")
    fun obtenerTodos(): Flow<List<Medicamento>>

    // Busca medicamentos cuyo nombre contiene el texto indicado.
    @Query(
        """
        SELECT * FROM Medicamento
        WHERE INSTR(LOWER(nombre), LOWER(:nombre)) > 0
        ORDER BY nombre, id
        """
    )
    fun buscarPorNombre(nombre: String): Flow<List<Medicamento>>

    // Un medicamento pertenece al perfil por su inventario o sus tratamientos.
    @Query("""SELECT * FROM Medicamento WHERE id = :id AND (
        EXISTS (SELECT 1 FROM Inventario WHERE medicamentoId = :id AND perfilId = :perfilId)
        OR EXISTS (SELECT 1 FROM Tratamiento WHERE medicamentoId = :id AND perfilId = :perfilId))""")
    fun observarPorPerfil(perfilId: Long, id: Long): Flow<Medicamento?>

}
