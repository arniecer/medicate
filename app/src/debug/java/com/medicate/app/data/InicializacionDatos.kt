package com.medicate.app.data

import android.content.Context
import com.medicate.app.data.local.database.AppDatabase
import com.medicate.app.data.repository.AppRepositorio
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

object InicializacionDatos {
    private val bloqueo = Mutex()
    suspend fun preparar(contexto: Context, base: AppDatabase, repositorios: AppRepositorio) = withContext(Dispatchers.IO) {
        bloqueo.withLock {
            val preferencias = contexto.getSharedPreferences("inicializacion_demo", Context.MODE_PRIVATE)
            if (!preferencias.getBoolean("completada", false)) {
                DatosPrueba.cargar(base, repositorios)
                // Si el proceso termina antes de guardar la marca, la comprobación de Room evita duplicados.
                check(preferencias.edit().putBoolean("completada", true).commit()) { "No se pudo guardar la inicialización" }
            }
        }
    }
}
