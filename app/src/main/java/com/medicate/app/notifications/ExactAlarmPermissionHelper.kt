package com.medicate.app.notifications

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings

// Utilidad para comprobar y solicitar el acceso especial a alarmas exactas.
// Desde Android 14 el permiso SCHEDULE_EXACT_ALARM no se concede por defecto en apps nuevas.
object ExactAlarmPermissionHelper {

    // Devuelve true si la app puede programar alarmas exactas en el dispositivo actual.
    fun hasExactAlarmPermission(context: Context): Boolean {
        // Antes de Android 12 (S) no existe el acceso especial a alarmas exactas.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return true
        }

        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    // Abre la pantalla de ajustes donde el usuario concede el acceso a alarmas exactas.
    fun requestExactAlarmPermission(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            return
        }

        val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
            data = Uri.parse("package:${context.packageName}")
            // Permite abrir los ajustes aunque se use un Context que no sea una Activity.
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
