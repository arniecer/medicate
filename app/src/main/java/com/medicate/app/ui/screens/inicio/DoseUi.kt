package com.medicate.app.ui.screens.inicio

import java.time.LocalTime
import com.medicate.app.data.local.relation.TomaConMedicamento

data class DoseUi(
    val id: Long,
    val time: LocalTime,
    val medicationName: String,
    val detail: String,
    val taken: Boolean,
    val estado: String = if (taken) "tomada" else "pendiente"
)

fun TomaConMedicamento.aUi() = DoseUi(toma.id, LocalTime.parse(toma.horaProgramada), nombreMedicamento,
    "${numero(toma.cantidadProgramada)} ${toma.unidad}", toma.estado == "tomada", toma.estado)

fun numero(valor: Double): String = java.math.BigDecimal.valueOf(valor).stripTrailingZeros().toPlainString()
