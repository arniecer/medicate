package com.medicate.app.data.local.relation

import androidx.room.Embedded
import com.medicate.app.data.local.entity.Toma

data class TomaConMedicamento(
    @Embedded val toma: Toma,
    val nombreMedicamento: String
)
