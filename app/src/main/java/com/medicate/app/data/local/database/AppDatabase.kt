package com.medicate.app.data.local.database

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
    version = 1
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun perfilDao(): PerfilDao

    abstract fun medicamentoDao(): MedicamentoDao

    abstract fun tratamientoDao(): TratamientoDao

    abstract fun horarioDao(): HorarioDao

    abstract fun tomaDao(): TomaDao

    abstract fun inventarioDao(): InventarioDao

    abstract fun renovacionDao(): RenovacionDao
}
