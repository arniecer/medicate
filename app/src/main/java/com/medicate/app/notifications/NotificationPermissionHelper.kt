package com.medicate.app.notifications

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

// Utilidad para comprobar si la app tiene permiso para mostrar notificaciones locales.
// Centraliza la diferencia de comportamiento entre Android 12 o inferior y Android 13 (API 33)+.
object NotificationPermissionHelper {

    // Devuelve true si la app puede emitir notificaciones en el dispositivo actual.
    fun hasNotificationPermission(context: Context): Boolean {
        // Antes de Android 13 (TIRAMISU) no existía POST_NOTIFICATIONS en tiempo de ejecución.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return true
        }

        // En Android 13 o superior consulta el estado actual del permiso concedido al paquete.
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }
}