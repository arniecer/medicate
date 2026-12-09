package com.medicate.app.data.repository

enum class DiscrepanciaInventario { SinInventario, StockInsuficiente, UnidadesIncompatibles }

data class ResultadoRegistroToma(val discrepancia: DiscrepanciaInventario? = null)
