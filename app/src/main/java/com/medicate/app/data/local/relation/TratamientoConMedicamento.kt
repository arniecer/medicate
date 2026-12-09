package com.medicate.app.data.local.relation

import androidx.room.Relation
import com.medicate.app.data.local.entity.Medicamento
import com.medicate.app.data.local.entity.Horario
import androidx.room.Embedded
import com.medicate.app.data.local.entity.Tratamiento

data class TratamientoConMedicamento(
    @Embedded val tratamiento: Tratamiento,
    val nombreMedicamento: String,
    @Relation(parentColumn = "medicamentoId", entityColumn = "id") val medicamento: Medicamento,
    @Relation(parentColumn = "id", entityColumn = "tratamientoId") val horarios: List<Horario>
)
