package com.medicate.app.ui.screens.perfiles

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.medicate.app.R
import com.medicate.app.data.local.entity.Perfil
import com.medicate.app.ui.components.EstadoOperacion
import com.medicate.app.viewmodel.PerfilesViewModel

@Composable
fun PantallaPerfiles(
    vm: PerfilesViewModel,
    alSeleccionar: (Long) -> Unit,
    alCrear: () -> Unit,
    alEditar: (Long) -> Unit
) {
    val perfiles by vm.perfiles.collectAsStateWithLifecycle()
    val cargando by vm.cargando.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var editando by rememberSaveable { mutableStateOf(false) }
    val modoEdicion = editando && perfiles.isNotEmpty()

    BackHandler(enabled = modoEdicion) { editando = false }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.app_name),
                modifier = Modifier.padding(horizontal = 48.dp),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            if (perfiles.isNotEmpty()) {
                IconButton(
                    onClick = { editando = !modoEdicion },
                    modifier = Modifier.align(Alignment.CenterEnd)
                ) {
                    Icon(
                        imageVector = if (modoEdicion) Icons.Default.Done else Icons.Default.Edit,
                        contentDescription = if (modoEdicion) "Listo" else "Gestionar perfiles"
                    )
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.widthIn(max = 400.dp).fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 24.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "¿Quién eres? Elige tu perfil",
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center
                    )
                    EstadoOperacion(cargando, error)
                    if (modoEdicion) {
                        Text(
                            text = "Toca un perfil para editarlo",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            items(perfiles, key = { it.id }) { perfil ->
                TarjetaPerfil(perfil, modoEdicion) {
                    if (modoEdicion) alEditar(perfil.id) else alSeleccionar(perfil.id)
                }
            }
            item(key = "anadir-perfil") {
                OpcionAnadirPerfil {
                    editando = false
                    alCrear()
                }
            }
        }
    }
}

@Composable
private fun TarjetaPerfil(perfil: Perfil, modoEdicion: Boolean, alPulsar: () -> Unit) {
    val esquema = MaterialTheme.colorScheme
    val (fondo, contenido) = when (perfil.id % 3L) {
        0L -> esquema.primaryContainer to esquema.onPrimaryContainer
        1L -> esquema.secondaryContainer to esquema.onSecondaryContainer
        else -> esquema.tertiaryContainer to esquema.onTertiaryContainer
    }
    val iniciales = remember(perfil.nombre) {
        perfil.nombre.trim().split(Regex("\\s+"), limit = 3)
            .filter { it.isNotEmpty() }.take(2)
            .joinToString("") { String(Character.toChars(it.codePointAt(0))) }
            .uppercase().ifBlank { "?" }
    }
    val forma = RoundedCornerShape(12.dp)

    Column(
        modifier = Modifier.clip(forma).clickable(
            role = Role.Button,
            onClickLabel = if (modoEdicion) "Editar perfil" else "Seleccionar perfil",
            onClick = alPulsar
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(forma).background(fondo),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = iniciales,
                modifier = Modifier.clearAndSetSemantics {},
                style = MaterialTheme.typography.displaySmall,
                color = contenido,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            if (modoEdicion) {
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                    shape = CircleShape,
                    color = esquema.surface,
                    contentColor = esquema.onSurface
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        modifier = Modifier.padding(6.dp).size(18.dp)
                    )
                }
            }
        }
        Text(
            text = perfil.nombre,
            modifier = Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun OpcionAnadirPerfil(alPulsar: () -> Unit) {
    val esquema = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(
            role = Role.Button,
            onClick = alPulsar
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(0.66f),
                shape = CircleShape,
                color = esquema.surface,
                contentColor = esquema.primary,
                border = BorderStroke(1.dp, esquema.outline)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(32.dp))
                }
            }
        }
        Text(
            text = "Añadir perfil",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
    }
}
