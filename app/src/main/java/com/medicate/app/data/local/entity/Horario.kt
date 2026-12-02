package com.medicate.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "Horario",
    foreignKeys = [
        ForeignKey(
            entity = Tratamiento::class,
            parentColumns = ["id"],
            childColumns = ["tratamientoId"],
            onDelete = ForeignKey.NO_ACTION
        )
    ],
    indices = [
        Index("tratamientoId")
    ]
)
data class Horario(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val tratamientoId: Long,
    val hora: String,
    val diasSemana: String,
    val cantidadPorToma: Double,
    val unidad: String,
    val activo: Boolean = true
)
