package com.medicate.app.ui.screens.renovaciones

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.medicate.app.ui.theme.MedicateTheme

enum class NoticeType(val label: String) {
    RENEWAL("Receta"),
    LOW_STOCK("Stock")
}

data class NoticeItem(
    val id: Int,
    val type: NoticeType,
    val title: String,
    val detail: String,
    val daysLeft: Int?,
    val resolved: Boolean
)

private enum class NoticeFilter(val label: String) {
    ALL("Todos"),
    RENEWALS("Renovaciones"),
    LOW_STOCK("Stock bajo")
}

@Composable
fun RenewalsScreen(
    notices: List<NoticeItem>,
    onResolve: (Int) -> Unit
) {
    var filter by rememberSaveable { mutableStateOf(NoticeFilter.ALL) }

    val visible = notices.filter {
        when (filter) {
            NoticeFilter.ALL -> true
            NoticeFilter.RENEWALS -> it.type == NoticeType.RENEWAL
            NoticeFilter.LOW_STOCK -> it.type == NoticeType.LOW_STOCK
        }
    }
    val pending = visible.filter { !it.resolved }
    val done = visible.filter { it.resolved }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Avisos y renovaciones", style = MaterialTheme.typography.headlineMedium)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NoticeFilter.entries.forEach { option ->
                FilterChip(
                    selected = filter == option,
                    onClick = { filter = option },
                    label = { Text(option.label) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item { Text("Pendientes", style = MaterialTheme.typography.titleMedium) }
            if (pending.isEmpty()) {
                item { Text("No hay avisos pendientes") }
            }
            items(pending, key = { it.id }) { notice ->
                NoticeRow(notice = notice, onResolve = { onResolve(notice.id) })
            }

            item { Text("Completados", style = MaterialTheme.typography.titleMedium) }
            if (done.isEmpty()) {
                item { Text("Aún no has completado ningún aviso") }
            }
            items(done, key = { it.id }) { notice ->
                NoticeRow(notice = notice, onResolve = { onResolve(notice.id) })
            }
        }
    }
}

@Composable
private fun NoticeRow(notice: NoticeItem, onResolve: () -> Unit) {
    OutlinedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "${notice.type.label}: ${notice.title}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(notice.detail)
                if (!notice.resolved && notice.daysLeft != null) {
                    Text(
                        daysText(notice.daysLeft),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (notice.daysLeft <= 3) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
            Checkbox(
                checked = notice.resolved,
                onCheckedChange = { if (it) onResolve() },
                enabled = !notice.resolved
            )
        }
    }
}

private fun daysText(days: Int): String = when {
    days < 0 -> "Vencida"
    days == 0 -> "Vence hoy"
    days == 1 -> "Queda 1 día"
    else -> "Quedan $days días"
}

@Preview(showBackground = true)
@Composable
private fun RenewalsScreenPreview() {
    MedicateTheme {
        var notices by remember {
            mutableStateOf(
                listOf(
                    NoticeItem(1, NoticeType.RENEWAL, "Renovar Enalapril", "La receta acaba pronto", 2, false),
                    NoticeItem(2, NoticeType.LOW_STOCK, "Comprar Atorvastatina", "Quedan 5 unidades", null, false),
                    NoticeItem(3, NoticeType.RENEWAL, "Renovar Metformina", "Receta hasta el 31/12", 20, false),
                    NoticeItem(4, NoticeType.RENEWAL, "Renovar Omeprazol", "Ya renovada", null, true)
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
}