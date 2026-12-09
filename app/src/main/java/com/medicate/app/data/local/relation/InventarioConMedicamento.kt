package com.medicate.app.data.local.relation

import androidx.room.Embedded
import com.medicate.app.data.local.entity.Inventario

data class InventarioConMedicamento(
    @Embedded val inventario: Inventario,
    val nombreMedicamento: String
)
