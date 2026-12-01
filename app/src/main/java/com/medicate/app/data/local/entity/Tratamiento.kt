package com.medicate.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "Tratamiento",
    foreignKeys = [
        ForeignKey(
            entity = Perfil::class,
            parentColumns = ["id"],
            childColumns = ["perfilId"],
            onDelete = ForeignKey.NO_ACTION
        ),
        ForeignKey(
            entity = Medicamento::class,
            parentColumns = ["id"],
            childColumns = ["medicamentoId"],
            onDelete = ForeignKey.NO_ACTION
        )
    ],
    indices = [
        Index("perfilId"),
        Index("medicamentoId")
    ]
)
data class Tratamiento(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val perfilId: Long,
    val medicamentoId: Long,
    val fechaInicio: String,
    val fechaFin: String? = null,
    val activo: Boolean = true,
    val instrucciones: String? = null
)
