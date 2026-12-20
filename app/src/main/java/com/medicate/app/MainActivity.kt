package com.medicate.app

import com.medicate.app.data.local.database.AppDatabase
import com.medicate.app.data.repository.AppRepositorio

import android.os.Bundle
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Button
import androidx.lifecycle.lifecycleScope
import com.medicate.app.data.InicializacionDatos
import com.medicate.app.notifications.MedicationReminderSync
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.medicate.app.ui.navigation.AppNavigation
import com.medicate.app.ui.theme.MedicateTheme

class MainActivity : ComponentActivity() {
    lateinit var repositorios: AppRepositorio
        private set

    private var preparando by mutableStateOf(true)
    private var errorInicial by mutableStateOf<String?>(null)

    private fun preparar() {
        preparando = true
        errorInicial = null
        lifecycleScope.launch {
            try {
                val db = AppDatabase.obtenerInstancia(applicationContext)
                InicializacionDatos.preparar(applicationContext, db, repositorios)
                MedicationReminderSync(applicationContext, db).sincronizarTodasLasAlarmas()
            }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { errorInicial = e.message ?: "No se pudo preparar la base de datos" }
            finally { preparando = false }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repositorios = AppRepositorio(AppDatabase.obtenerInstancia(applicationContext))
        preparar()
        enableEdgeToEdge()

        setContent {
            MedicateTheme {
                if (preparando) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("Preparando datos…") }
                else if (errorInicial != null) Column {
                    Text(errorInicial.orEmpty())
                    Button(onClick = ::preparar) { Text("Reintentar") }
                } else AppNavigation(repositorios)
            }
        }
    }
}
