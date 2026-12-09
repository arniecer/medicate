package com.medicate.app.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.medicate.app.data.local.entity.Tratamiento
import com.medicate.app.data.local.entity.Horario

data class TratamientoConHorarios(
    @Embedded val tratamiento: Tratamiento,
    @Relation(parentColumn = "id", entityColumn = "tratamientoId") val horarios: List<Horario>
)
