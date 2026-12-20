package com.medicate.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.medicate.app.data.local.database.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Reprograma las alarmas activas cuando el dispositivo termina de arrancar,
 * ya que AlarmManager descarta las alarmas registradas al reiniciar.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val db = AppDatabase.obtenerInstancia(appContext)
                MedicationReminderSync(appContext, db).sincronizarTodasLasAlarmas()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
