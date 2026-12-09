package com.medicate.app.notifications

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.annotation.RequiresPermission

// Receptor de difusión invocado por AlarmManager cuando llega la hora de una alarma programada.
// Extrae los datos del Intent y delega la emisión de la notificación a MedicationNotificationHelper.
class MedicationReminderReceiver : BroadcastReceiver() {

    // Se ejecuta en el hilo principal cuando el sistema dispara el PendingIntent asociado a la alarma.
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    override fun onReceive(context: Context, intent: Intent) {
        // Recupera el ID de notificación o usa uno por defecto si no venía informado en el Intent.
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, DEFAULT_NOTIFICATION_ID)

        // Si falta el título o el mensaje, se aborta de forma segura para no mostrar avisos vacíos.
        val title = intent.getStringExtra(EXTRA_TITLE) ?: return
        val message = intent.getStringExtra(EXTRA_MESSAGE) ?: return

        // Usa el canal indicado en el Intent o cae en el canal general de recordatorios.
        val channelId = intent.getStringExtra(EXTRA_CHANNEL_ID)
            ?: MedicationNotificationHelper.DEFAULT_CHANNEL_ID

        // Se usa applicationContext para evitar retener referencias ligadas al ciclo de vida del receptor.
        val notificationHelper = MedicationNotificationHelper(context.applicationContext)
        notificationHelper.showNotification(
            notificationId = notificationId,
            title = title,
            message = message,
            channelId = channelId
        )
    }

    companion object {
        // Claves de los extras enviados dentro del Intent al construir el PendingIntent.
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_MESSAGE = "extra_message"
        const val EXTRA_CHANNEL_ID = "extra_channel_id"

        // Identificador de respaldo si no se especifica un ID concreto para la notificación.
        private const val DEFAULT_NOTIFICATION_ID = 1000
    }
}