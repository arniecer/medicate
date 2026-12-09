package com.medicate.app.notifications

import android.content.Context

// Fachada desacoplada para programar y cancelar recordatorios desde cualquier capa de la app.
// Oculta MedicationAlarmScheduler y el uso de applicationContext tras una API sencilla.
object MedicationReminderApi {

    // Programa una notificación local para el instante indicado (triggerAtMillis en milisegundos).
    // Si se reutiliza el mismo requestCode, se sobrescribe una alarma previa con ese código.
    // notificationId identifica la notificación en la bandeja y por defecto coincide con requestCode.
    // Devuelve true si la alarma es exacta; false si se usó el respaldo inexacto.
    fun scheduleNotification(
        context: Context,
        title: String,
        message: String,
        triggerAtMillis: Long,
        requestCode: Int,
        notificationId: Int = requestCode
    ): Boolean {
        // Usa applicationContext para evitar retener referencias ligadas a ciclos de vida cortos.
        val scheduler = MedicationAlarmScheduler(context.applicationContext)
        return scheduler.scheduleReminder(
            requestCode = requestCode,
            triggerAtMillis = triggerAtMillis,
            title = title,
            message = message,
            notificationId = notificationId
        )
    }

    // Cancela una alarma programada previamente identificándola por su requestCode.
    fun cancelNotification(
        context: Context,
        requestCode: Int
    ) {
        val scheduler = MedicationAlarmScheduler(context.applicationContext)
        scheduler.cancelReminder(requestCode)
    }
}