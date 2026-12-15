package com.medicate.app.viewmodel

import android.database.sqlite.SQLiteException

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medicate.app.data.local.entity.Perfil
import com.medicate.app.data.repository.PerfilRepositorio
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.catch

// Ejemplo de inyección por constructor; la pantalla decide qué perfil seleccionar.
class PerfilesViewModel(private val repositorio: PerfilRepositorio) : ViewModel() {
    private val errorMutable = MutableStateFlow<String?>(null)
    val error = errorMutable.asStateFlow()
    private val cargandoMutable = MutableStateFlow(true)
    val cargando = cargandoMutable.asStateFlow()
    private val guardandoMutable = MutableStateFlow(false)
    val guardando = guardandoMutable.asStateFlow()
    val perfiles = repositorio.obtenerTodos().onEach { cargandoMutable.value = false }.catch { e ->
        if (e is CancellationException) throw e
        cargandoMutable.value = false
        errorMutable.value = e.message ?: "No se pueden cargar los perfiles"
    }.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    fun crearPerfil(nombre: String, informarError: (String) -> Unit) {
        guardar(nombre, null, {}, informarError)
    }

    fun guardar(nombre: String, perfil: Perfil?, terminado: () -> Unit, informarError: (String) -> Unit = {}) {
        if (guardandoMutable.value) return
        guardandoMutable.value = true
        errorMutable.value = null
        viewModelScope.launch {
            try {
                if (perfil == null) repositorio.insertar(Perfil(nombre = nombre))
                else repositorio.actualizar(perfil.copy(nombre = nombre))
                terminado()
            } catch (e: CancellationException) { throw e }
            catch (e: Exception) {
                val mensaje = e.message ?: "No se ha podido guardar el perfil"
                errorMutable.value = mensaje
                informarError(mensaje)
            } finally { guardandoMutable.value = false }
        }
    }
}
