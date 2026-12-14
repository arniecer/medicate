package com.medicate.app.data

import android.content.Context
import com.medicate.app.data.local.database.AppDatabase
import com.medicate.app.data.repository.AppRepositorio

object InicializacionDatos {
    suspend fun preparar(contexto: Context, base: AppDatabase, repositorios: AppRepositorio) {
        // Release no introduce datos de demostración.
    }
}
