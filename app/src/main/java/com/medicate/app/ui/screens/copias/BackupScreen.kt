package com.medicate.app.ui.screens.copias

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.medicate.app.ui.theme.MedicateTheme

private const val MIN_PASSWORD_LENGTH = 6

@Composable
fun BackupScreen(
    onExport: (String) -> Unit,
    onImport: (String) -> Unit
) {
    var exportPassword by rememberSaveable { mutableStateOf("") }
    var exportConfirm by rememberSaveable { mutableStateOf("") }
    var importPassword by rememberSaveable { mutableStateOf("") }

    val tooShort = exportPassword.isNotEmpty() && exportPassword.length < MIN_PASSWORD_LENGTH
    val mismatch = exportConfirm.isNotEmpty() && exportPassword != exportConfirm
    val canExport = exportPassword.length >= MIN_PASSWORD_LENGTH &&
            exportPassword == exportConfirm

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text("Importar y exportar", style = MaterialTheme.typography.headlineMedium)

        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Exportar datos", style = MaterialTheme.typography.titleMedium)
                Text("Crea un archivo cifrado con todos los perfiles, medicamentos y tomas.")

                OutlinedTextField(
                    value = exportPassword,
                    onValueChange = { exportPassword = it },
                    label = { Text("Contraseña") },
                    singleLine = true,
                    isError = tooShort,
                    supportingText = {
                        if (tooShort) Text("Mínimo $MIN_PASSWORD_LENGTH caracteres")
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = exportConfirm,
                    onValueChange = { exportConfirm = it },
                    label = { Text("Repetir contraseña") },
                    singleLine = true,
                    isError = mismatch,
                    supportingText = {
                        if (mismatch) Text("Las contraseñas no coinciden")
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Guarda bien la contraseña: sin ella no se podrá recuperar la copia.",
                    style = MaterialTheme.typography.labelMedium
                )

                Button(
                    onClick = { onExport(exportPassword) },
                    enabled = canExport,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Exportar datos")
                }
            }
        }

        OutlinedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Importar datos", style = MaterialTheme.typography.titleMedium)
                Text("Recupera tus datos desde un archivo exportado anteriormente.")

                OutlinedTextField(
                    value = importPassword,
                    onValueChange = { importPassword = it },
                    label = { Text("Contraseña de la copia") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = { onImport(importPassword) },
                    enabled = importPassword.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Importar datos")
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BackupScreenPreview() {
    MedicateTheme {
        BackupScreen(onExport = {}, onImport = {})
    }
}