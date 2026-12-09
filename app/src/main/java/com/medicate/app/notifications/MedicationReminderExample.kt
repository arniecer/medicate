package com.medicate.app.notifications

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

// Composable de ejemplo para probar la programación de notificaciones locales desde la UI.
// Gestiona el permiso POST_NOTIFICATIONS en Android 13+ y delega el envío en MedicationReminderApi.
@Composable
fun TestReminder(modifier: Modifier = Modifier) {
    val context = LocalContext.current

    // Acción reutilizable que programa la alarma de prueba 5 segundos en el futuro.
    val scheduleAction = {
        MedicationReminderApi.scheduleNotification(
            context = context,
            title = "Ibuprofeno 600 mg",
            message = "Toma programada de prueba",
            triggerAtMillis = System.currentTimeMillis() + 5_000L,
            requestCode = 2001
        )
    }

    // Guarda en estado si el permiso de notificaciones está concedido para recomponer la UI si cambia.
    var hasPermission by remember {
        mutableStateOf(NotificationPermissionHelper.hasNotificationPermission(context))
    }

    // Lanzador ligado al ciclo de vida del Composable para solicitar POST_NOTIFICATIONS en tiempo de ejecución.
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        // Si el usuario acepta el permiso en el diálogo del sistema, programa la alarma de inmediato.
        if (granted) {
            scheduleAction()
        }
    }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Button(
            onClick = {
                // Revisa tanto el estado recordado como el permiso actual del sistema por si cambió en Ajustes.
                if (hasPermission || NotificationPermissionHelper.hasNotificationPermission(context)) {
                    hasPermission = true
                    scheduleAction()
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    // En Android 13 (API 33) o superior es obligatorio pedir POST_NOTIFICATIONS antes de mostrar avisos.
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        ) {
            Text("Programar notificación en 5s")
        }
    }
}