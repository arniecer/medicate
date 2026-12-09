package com.medicate.app.data.repository

import com.medicate.app.data.local.database.AppDatabase

class AppRepositorio(baseDeDatos: AppDatabase) {
    val perfilRepositorio = PerfilRepositorio(baseDeDatos.perfilDao())
    val medicamentoRepositorio = MedicamentoRepositorio(baseDeDatos.medicamentoDao())
    val tratamientoRepositorio = TratamientoRepositorio(baseDeDatos)
    val tomaRepositorio = TomaRepositorio(baseDeDatos)
    val inventarioRepositorio = InventarioRepositorio(baseDeDatos)
    val renovacionRepositorio = RenovacionRepositorio(baseDeDatos)
}
