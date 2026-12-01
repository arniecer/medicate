package com.medicate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "Medicamento")
data class Medicamento(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val nombre: String,
    val principioActivo: String? = null,
    val concentracion: String? = null,
    val formato: String? = null,
    val viaAdministracion: String? = null,
    val codigoCima: String? = null,
    val urlProspecto: String? = null
)
