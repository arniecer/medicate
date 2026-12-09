package com.medicate.app

import com.medicate.app.data.local.database.AppDatabase
import com.medicate.app.data.repository.AppRepositorio

import android.os.Bundle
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        repositorios = AppRepositorio(AppDatabase.obtenerInstancia(applicationContext))
        enableEdgeToEdge()

        setContent {
            MedicateTheme {
                AppNavigation(repositorios)
            }
        }
    }
}
