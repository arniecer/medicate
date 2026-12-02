package com.medicate.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "Perfil")
data class Perfil(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val nombre: String
)
