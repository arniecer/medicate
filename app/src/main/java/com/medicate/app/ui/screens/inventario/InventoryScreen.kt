package com.medicate.app.ui.screens.inventario

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.medicate.app.ui.theme.MedicateTheme

data class InventoryItem(
    val id: Long,
    val name: String,
    val quantity: Double,
    val minimum: Double,
    val capacity: Double,
    val unit: String = "uds"
){
    val isLow: Boolean get() = quantity <= minimum
}

@Composable
fun InventoryScreen(
    items: List<InventoryItem>,
    onItemClick: (Long) -> Unit,
    onAddStock: () -> Unit,
    onAddMedication: () -> Unit = {},
    loading: Boolean = false
){
    var query by rememberSaveable { mutableStateOf("") }
    val filtered = items.filter { it.name.contains(query, ignoreCase = true) }
    val lowCount = items.count { it.isLow }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Inventario", style = MaterialTheme.typography.headlineMedium)

        Text(
            if (lowCount > 0){
                "${items.size} medicamentos · $lowCount con stock bajo"
            }else{
                "${items.size} medicamentos"
            }
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Buscar medicamentos") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (filtered.isEmpty() && !loading){
                item { Text("No hay medicamentos que coincidan") }
            }
            items(filtered, key = { it.id }) { item ->
                InventoryRow(item = item, onClick = { onItemClick(item.id)})
            }
        }

        androidx.compose.material3.OutlinedButton(onClick = onAddMedication, modifier = Modifier.fillMaxWidth()) { Text("+ Añadir medicamento") }
        Button(
            onClick = onAddStock,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("+ Registrar reposición")
        }
    }
}

@Composable
private fun InventoryRow(item: InventoryItem, onClick: () -> Unit){
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(item.name, style = MaterialTheme.typography.titleMedium)
                Text("${com.medicate.app.ui.screens.inicio.numero(item.quantity)} ${item.unit}")
            }

            LinearProgressIndicator(
                progress = { (item.quantity.toFloat() / item.capacity.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth()
            )
            if (item.isLow){
                Text(
                    "Stock bajo (mínimo ${com.medicate.app.ui.screens.inicio.numero(item.minimum)})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun InventoryScreenPreview(){
    MedicateTheme {
        InventoryScreen(
            items = listOf(
                InventoryItem(1, "Enalapril 10 mg", quantity = 12.0, minimum = 10.0, capacity = 28.0),
                InventoryItem(2, "Metformina 850 mg", quantity = 40.0, minimum = 10.0, capacity = 60.0),
                InventoryItem(3, "Atorvastatina 20 mg", quantity = 5.0, minimum = 7.0, capacity = 28.0),
                InventoryItem(4, "Omeprazol 20 mg", quantity = 22.0, minimum = 7.0, capacity = 28.0)
            ),
            onItemClick = {},
            onAddStock = {}
        )
    }
}