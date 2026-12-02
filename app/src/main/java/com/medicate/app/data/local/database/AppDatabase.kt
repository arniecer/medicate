package com.medicate.app.data.local.database

import android.content.Context
import androidx.room.Room
import androidx.room.Database
import androidx.room.RoomDatabase
import com.medicate.app.data.local.dao.HorarioDao
import com.medicate.app.data.local.dao.InventarioDao
import com.medicate.app.data.local.dao.MedicamentoDao
import com.medicate.app.data.local.dao.PerfilDao
import com.medicate.app.data.local.dao.RenovacionDao
import com.medicate.app.data.local.dao.TomaDao
import com.medicate.app.data.local.dao.TratamientoDao
import com.medicate.app.data.local.entity.Horario
import com.medicate.app.data.local.entity.Inventario
import com.medicate.app.data.local.entity.Medicamento
import com.medicate.app.data.local.entity.Perfil
import com.medicate.app.data.local.entity.Renovacion
import com.medicate.app.data.local.entity.Toma
import com.medicate.app.data.local.entity.Tratamiento

@Database(
    entities = [
        Perfil::class,
        Medicamento::class,
        Tratamiento::class,
        Horario::class,
        Toma::class,
        Inventario::class,
        Renovacion::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    companion object {
        @Volatile
        private var instancia: AppDatabase? = null

        fun obtenerInstancia(context: Context): AppDatabase =
            instancia ?: synchronized(this) {
                instancia ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "medicate.db"
                ).build().also { instancia = it }
            }
    }


    abstract fun perfilDao(): PerfilDao

    abstract fun medicamentoDao(): MedicamentoDao

    abstract fun tratamientoDao(): TratamientoDao

    abstract fun horarioDao(): HorarioDao

    abstract fun tomaDao(): TomaDao

    abstract fun inventarioDao(): InventarioDao

    abstract fun renovacionDao(): RenovacionDao
}
