package com.medicate.app.ui.screens.renovaciones

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

@Composable
fun RenewalsRoute(profileId: Long) {
    // Datos de prueba: se sustituirán por los de la base de datos.
    var notices by remember {
        mutableStateOf(
            listOf(
                NoticeItem(1, NoticeType.RENEWAL, "Renovar Enalapril", "La receta acaba pronto", 2, false),
                NoticeItem(2, NoticeType.LOW_STOCK, "Comprar Atorvastatina", "Quedan 5 unidades", null, false),
                NoticeItem(3, NoticeType.RENEWAL, "Renovar Omeprazol", "Ya renovada", null, true)
            )
        )
    }
    RenewalsScreen(
        notices = notices,
        onResolve = { id ->
            notices = notices.map { if (it.id == id) it.copy(resolved = true) else it }
        }
    )
}