package com.medicate.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent

/**
 * Encapsula la programación y cancelación de alarmas locales para recordatorios de medicación
 * mediante [AlarmManager] y un [PendingIntent] dirigido a [MedicationReminderReceiver].
 *
 * Está desacoplado de la interfaz de usuario y del origen de datos para poder invocarse
 * desde ViewModels, casos de uso, repositorios o receptores del sistema.
 */
class MedicationAlarmScheduler(
    private val context: Context
) {

    // Servicio del sistema encargado de registrar y disparar alarmas en momentos futuros.
    private val alarmManager: AlarmManager =
        context.getSystemService(AlarmManager::class.java)

    /**
     * Programa una alarma para mostrar un recordatorio en el instante indicado.
     *
     * @param requestCode Identificador único de la alarma/PendingIntent; si coincide con una
     * alarma ya registrada, la reemplazará.
     * @param triggerAtMillis Instante de disparo en milisegundos de época.
     * @param title Título que mostrará la notificación al dispararse.
     * @param message Cuerpo del mensaje de la notificación.
     * @param notificationId Identificador de la notificación en la bandeja del sistema.
     * @param channelId Canal de notificación al que se asociará el aviso.
     * @return `true` si la alarma se programó como exacta; `false` si se usó el respaldo inexacto.
     */
    fun scheduleReminder(
        requestCode: Int,
        triggerAtMillis: Long,
        title: String,
        message: String,
        notificationId: Int = requestCode,
        channelId: String = MedicationNotificationHelper.DEFAULT_CHANNEL_ID
    ): Boolean {
        val pendingIntent = buildPendingIntent(
            requestCode = requestCode,
            title = title,
            message = message,
            notificationId = notificationId,
            channelId = channelId
        )

        // En Android 12+ (API 31) se requiere acceso especial a alarmas exactas.
        val usaAlarmaExacta = ExactAlarmPermissionHelper.hasExactAlarmPermission(context)

        if (usaAlarmaExacta) {
            // RTC_WAKEUP usa el reloj del sistema y despierta el dispositivo si está en reposo.
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } else {
            // Respaldo aproximado cuando no se pueden programar alarmas exactas, evitando SecurityException.
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }

        return usaAlarmaExacta
    }

    /**
     * Cancela una alarma programada previamente asociada al [requestCode] indicado.
     */
    fun cancelReminder(requestCode: Int) {
        // Reconstruye un PendingIntent equivalente al original para identificar la alarma en AlarmManager.
        val pendingIntent = buildPendingIntent(
            requestCode = requestCode,
            title = "",
            message = "",
            notificationId = requestCode,
            channelId = MedicationNotificationHelper.DEFAULT_CHANNEL_ID
        )
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    /**
     * Construye el [PendingIntent] de tipo broadcast con los extras necesarios para
     * [MedicationReminderReceiver].
     */
    private fun buildPendingIntent(
        requestCode: Int,
        title: String,
        message: String,
        notificationId: Int,
        channelId: String
    ): PendingIntent {
        val intent = Intent(context, MedicationReminderReceiver::class.java).apply {
            putExtra(MedicationReminderReceiver.EXTRA_NOTIFICATION_ID, notificationId)
            putExtra(MedicationReminderReceiver.EXTRA_TITLE, title)
            putExtra(MedicationReminderReceiver.EXTRA_MESSAGE, message)
            putExtra(MedicationReminderReceiver.EXTRA_CHANNEL_ID, channelId)
        }

        // FLAG_IMMUTABLE es obligatorio en versiones modernas de Android; FLAG_UPDATE_CURRENT actualiza extras.
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
}