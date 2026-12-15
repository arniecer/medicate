package com.medicate.app.ui.components

import androidx.compose.material3.*
import androidx.compose.runtime.Composable

@Composable
fun EstadoOperacion(cargando: Boolean, mensaje: String?, reintentar: (() -> Unit)? = null) {
    if (cargando) LinearProgressIndicator()
    if (mensaje != null) {
        Text(mensaje, color = MaterialTheme.colorScheme.error)
        if (reintentar != null) TextButton(onClick = reintentar) { Text("Reintentar") }
    }
}
