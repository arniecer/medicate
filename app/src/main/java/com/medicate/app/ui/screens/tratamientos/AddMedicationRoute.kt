package com.medicate.app.ui.screens.tratamientos

import androidx.compose.runtime.Composable

@Composable
fun AddMedicationRoute(profileId: Long, onSaved: () -> Unit) {
    // Por ahora no guarda nada: cuando haya base de datos se guardará aquí.
    AddMedicationScreen(onSave = { onSaved() })
}