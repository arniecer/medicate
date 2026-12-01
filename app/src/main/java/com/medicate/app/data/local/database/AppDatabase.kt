package com.medicate.app.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.medicate.app.data.local.dao.ProfileDao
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

    abstract fun profileDao(): ProfileDao
}
