package com.medicate.app.ui.screens.inventario

import androidx.compose.runtime.Composable

// Datos de prueba: se sustituirán por los de la base de datos.
private val sampleItems = listOf(
    InventoryItem(1, "Enalapril 10 mg", quantity = 12, minimum = 10, capacity = 28),
    InventoryItem(2, "Metformina 850 mg", quantity = 40, minimum = 10, capacity = 60),
    InventoryItem(3, "Atorvastatina 20 mg", quantity = 5, minimum = 7, capacity = 28)
)

@Composable
fun InventoryRoute(
    profileId: Long,
    onOpenMedication: (Long) -> Unit
) {
    InventoryScreen(
        items = sampleItems,
        onItemClick = { id -> onOpenMedication(id.toLong()) },
        onAddStock = {}
    )
}