package com.medicate.app.notifications

import android.Manifest
import android.R
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.annotation.RequiresPermission
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.medicate.app.MainActivity

/**
 * Gestiona la creación de canales de notificación y la construcción/emisión de notificaciones
 * locales de medicación mediante [NotificationCompat] y [NotificationManagerCompat].
 *
 * Encapsula la lógica visual y de entrega de la notificación sin depender de Compose,
 * ViewModels ni mecanismos de programación temporal como [android.app.AlarmManager].
 */
class MedicationNotificationHelper(
    private val context: Context
) {

    /**
     * Crea o asegura la existencia del canal de notificación en el sistema antes de emitir avisos.
     * En versiones con canales (Android 8+), el sistema conserva configuraciones previas del usuario
     * si el canal ya existía con el mismo [channelId].
     */
    fun ensureChannel(
        channelId: String = DEFAULT_CHANNEL_ID,
        name: String = DEFAULT_CHANNEL_NAME,
        description: String = DEFAULT_CHANNEL_DESCRIPTION,
        importance: Int = NotificationManager.IMPORTANCE_HIGH
    ) {
        val channel = NotificationChannel(channelId, name, importance).apply {
            this.description = description
        }
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(channel)
    }

    /**
     * Construye y muestra una notificación de recordatorio asociada a [channelId].
     *
     * Requiere el permiso [Manifest.permission.POST_NOTIFICATIONS] en Android 13+ (API 33),
     * por lo que se anota con [RequiresPermission] para advertir en tiempo de compilación.
     *
     * @param notificationId Identificador de la notificación; reutilizarlo actualiza o reemplaza
     * una notificación previa con el mismo ID.
     * @param title Título principal de la notificación.
     * @param message Texto descriptivo o cuerpo del aviso.
     * @param channelId Identificador del canal al que pertenece la notificación.
     */
    @RequiresPermission(Manifest.permission.POST_NOTIFICATIONS)
    fun showNotification(
        notificationId: Int,
        title: String,
        message: String,
        channelId: String = DEFAULT_CHANNEL_ID
    ) {
        // Garantiza que el canal exista aunque se llame a showNotification directamente.
        ensureChannel(channelId = channelId)

        // Intent explícito para abrir MainActivity al pulsar la notificación.
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        // PendingIntent inmutable que delega en el sistema la apertura de la actividad.
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // Construye la notificación con compatibilidad entre versiones de Android.
        val notification = NotificationCompat.Builder(context, channelId)
            // En producción conviene sustituir el icono del sistema por un drawable propio de la app.
            .setSmallIcon(R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            // Elimina la notificación automáticamente cuando el usuario la toca.
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    companion object {
        // Identificador y metadatos por defecto para los recordatorios generales de medicación.
        const val DEFAULT_CHANNEL_ID = "medicate_reminders_channel"
        const val DEFAULT_CHANNEL_NAME = "Recordatorios de medicación"
        const val DEFAULT_CHANNEL_DESCRIPTION = "Avisos de tomas y renovaciones"
    }
}