package com.medicate.app.ui.screens.detallemedicamento

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.medicate.app.ui.theme.MedicateTheme

data class MedicationDetail(
    val name: String,
    val presentation: String,
    val profileName: String,
    val dose: String,
    val times: List<String>,
    val instructions: String,
    val remaining: Double,
    val minimum: Double,
    val unit: String = "unidades",
    val hasInventory: Boolean = true
)

@Composable
fun MedicationDetailScreen(
    detail: MedicationDetail,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onOpenLeaflet: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onBack) { Text("‹ Volver") }
            OutlinedButton(onClick = onEdit) { Text("Editar") }
        }

        Text(detail.name, style = MaterialTheme.typography.headlineMedium)
        Text(detail.presentation)
        Text("Perfil: ${detail.profileName}")

        DetailSection("Dosis") {
            Text(detail.dose)
        }
        DetailSection("Horarios programados") {
            Text(detail.times.joinToString("  ·  "))
        }
        DetailSection("Indicaciones") {
            Text(detail.instructions)
        }
        DetailSection("Cantidad restante") {
            if (detail.hasInventory) {
                Text("${com.medicate.app.ui.screens.inicio.numero(detail.remaining)} ${detail.unit}")
                Text("Mínimo: ${com.medicate.app.ui.screens.inicio.numero(detail.minimum)} ${detail.unit}")
            } else Text("Sin inventario registrado")
        }

        Button(
            onClick = onOpenLeaflet,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Ver prospecto oficial")
        }
        OutlinedButton(
            onClick = onEdit,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Editar medicamento")
        }
    }
}

@Composable
private fun DetailSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            content()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MedicationDetailScreenPreview() {
    MedicateTheme {
        MedicationDetailScreen(
            detail = MedicationDetail(
                name = "Enalapril 10 mg",
                presentation = "Comprimidos · caja de 28 unidades",
                profileName = "Ana Martín",
                dose = "1 comprimido (10 mg)",
                times = listOf("08:00", "21:00"),
                instructions = "Tomar con un vaso de agua. No suspender sin consultar al médico.",
                remaining = 12.0,
                minimum = 10.0
            ),
            onBack = {},
            onEdit = {},
            onOpenLeaflet = {}
        )
    }
}