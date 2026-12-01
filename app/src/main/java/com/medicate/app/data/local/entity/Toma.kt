package com.medicate.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "Toma",
    foreignKeys = [
        ForeignKey(
            entity = Horario::class,
            parentColumns = ["id"],
            childColumns = ["horarioId"],
            onDelete = ForeignKey.NO_ACTION
        )
    ],
    indices = [
        Index(value = ["horarioId", "fechaProgramada", "horaProgramada"], unique = true)
    ]
)
data class Toma(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val horarioId: Long,
    val fechaProgramada: String,
    val horaProgramada: String,
    val cantidadProgramada: Double,
    val unidad: String,
    val estado: String = "pendiente",
    val fechaReal: String? = null,
    val horaReal: String? = null
)
