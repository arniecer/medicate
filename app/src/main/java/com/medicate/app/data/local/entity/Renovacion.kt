package com.medicate.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "Renovacion",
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
data class Renovacion(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val tratamientoId: Long,
    val fechaPrevista: String,
    val diasAntelacion: Int = 3,
    val completada: Boolean = false,
    val notas: String? = null
)
