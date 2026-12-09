package com.medicate.app.viewmodel

import android.database.sqlite.SQLiteException

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medicate.app.data.local.entity.Perfil
import com.medicate.app.data.repository.PerfilRepositorio
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

// Ejemplo de inyección por constructor; la pantalla decide qué perfil seleccionar.
class PerfilesViewModel(private val repositorio: PerfilRepositorio) : ViewModel() {
    val perfiles = repositorio.obtenerTodos().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    fun crearPerfil(nombre: String, informarError: (String) -> Unit) {
        viewModelScope.launch {
            try {
                repositorio.insertar(Perfil(nombre = nombre))
            } catch (error: IllegalArgumentException) {
                informarError(error.message ?: "Datos incorrectos")
            } catch (error: SQLiteException) {
                informarError("No se ha podido guardar el perfil")
            }
        }
    }
}
