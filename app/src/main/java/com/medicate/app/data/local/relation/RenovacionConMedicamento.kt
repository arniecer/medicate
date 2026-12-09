package com.medicate.app.data.local.relation

import androidx.room.Embedded
import com.medicate.app.data.local.entity.Renovacion

data class RenovacionConMedicamento(
    @Embedded val renovacion: Renovacion,
    val nombreMedicamento: String
)
