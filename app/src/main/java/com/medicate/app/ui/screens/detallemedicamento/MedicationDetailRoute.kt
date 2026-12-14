package com.medicate.app.ui.screens.detallemedicamento

import androidx.compose.runtime.Composable

@Composable
fun MedicationDetailRoute(
    medicationId: Long,
    onBack: () -> Unit,
    onEdit: () -> Unit
) {
    // Datos de prueba: se sustituirán por los de la base de datos.
    MedicationDetailScreen(
        detail = MedicationDetail(
            name = "Enalapril 10 mg",
            presentation = "Comprimidos · caja de 28 unidades",
            profileName = "Ana Martín",
            dose = "1 comprimido (10 mg)",
            times = listOf("08:00", "21:00"),
            instructions = "Tomar con un vaso de agua. No suspender sin consultar al médico.",
            remaining = 12,
            minimum = 10
        ),
        onBack = onBack,
        onEdit = onEdit,
        onOpenLeaflet = {}
    )
}