package com.medicate.app.notifications

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.unit.dp

// Composable de ejemplo para probar la programación de notificaciones locales desde la UI.
// Gestiona los permisos POST_NOTIFICATIONS y de alarmas exactas, y delega el envío en MedicationReminderApi.
@Composable
fun TestReminder(modifier: Modifier = Modifier) {
    val context = LocalContext.current

    // Mensaje de estado para informar del resultado de la programación.
    var status by remember { mutableStateOf<String?>(null) }

    // Acción reutilizable que comprueba el acceso a alarmas exactas y programa la alarma de prueba.
    val scheduleAction = {
        if (!ExactAlarmPermissionHelper.hasExactAlarmPermission(context)) {
            status = "Concede el acceso a alarmas exactas y vuelve a pulsar"
            ExactAlarmPermissionHelper.requestExactAlarmPermission(context)
        } else {
            val exacta = MedicationReminderApi.scheduleNotification(
                context = context,
                title = "Ibuprofeno 600 mg",
                message = "Toma programada de prueba",
                triggerAtMillis = System.currentTimeMillis() + 5_000L,
                requestCode = 2001
            )
            status = if (exacta) {
                "Notificación exacta programada en 5 s"
            } else {
                "Notificación inexacta programada en 5 s"
            }
        }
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
        // Si el usuario acepta el permiso en el diálogo del sistema, continúa con la programación.
        if (granted) {
            scheduleAction()
        }
    }

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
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

            status?.let { mensaje ->
                Text(
                    text = mensaje,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
        }
    }
}
