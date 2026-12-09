# Sistema de Notificaciones y Alarmas Locales (Medícate)

Este documento describe la arquitectura, los componentes y el flujo de trabajo del subsistema de notificaciones y recordatorios locales de **Medícate**. El diseño sigue una separación estricta de responsabilidades entre la interfaz de usuario (Jetpack Compose), la lógica de negocio y los servicios del sistema operativo (`AlarmManager` y `NotificationManager`).

---

## 1. Arquitectura y Flujo de Ejecución

El sistema está diseñado para programar avisos exactos en el futuro sin depender de que la aplicación esté abierta o en primer plano:

1. **Invocación (`MedicationReminderApi`):** Desde cualquier capa (ViewModel, Caso de Uso, Repositorio o `BroadcastReceiver`), se solicita programar o cancelar un recordatorio indicando el título, mensaje, marca de tiempo (`triggerAtMillis`) y un identificador único (`requestCode`).
2. **Programación (`MedicationAlarmScheduler`):** Construye un `PendingIntent` explícito y registra la alarma en el `AlarmManager` del sistema usando `RTC_WAKEUP` para despertar el dispositivo si se encuentra en reposo.
3. **Disparo del Sistema (`MedicationReminderReceiver`):** Al llegar la hora programada, Android ejecuta este `BroadcastReceiver`, el cual extrae los metadatos del `Intent`.
4. **Emisión Visual (`MedicationNotificationHelper`):** El receptor delega en este helper la creación/verificación del canal de notificaciones y la publicación del aviso en la bandeja del sistema.

---

## 2. Desglose de Componentes

### Componentes Principales (Producción)

* **`MedicationReminderApi.kt`**
  * **Rol:** Fachada (punto de entrada único).
  * **Responsabilidad:** Expone los métodos estáticos `scheduleNotification(...)` y `cancelNotification(...)` ocultando la instanciación de `MedicationAlarmScheduler` y asegurando el uso de `applicationContext` para evitar fugas de memoria.
* **`MedicationAlarmScheduler.kt`**
  * **Rol:** Gestor de `AlarmManager`.
  * **Responsabilidad:** Registra y cancela alarmas en el sistema. En Android 12+ (API 31+) verifica `canScheduleExactAlarms()` para usar `setExactAndAllowWhileIdle()`, aplicando un respaldo seguro con `setAndAllowWhileIdle()` si el permiso de alarmas exactas no está concedido.
* **`MedicationReminderReceiver.kt`**
  * **Rol:** Receptor de eventos del sistema (`BroadcastReceiver`).
  * **Responsabilidad:** Escucha el disparo de `AlarmManager`, recupera el título, mensaje, canal e ID de notificación desde los extras del `Intent` y llama a `MedicationNotificationHelper`. Debe estar registrado en `AndroidManifest.xml`.
* **`MedicationNotificationHelper.kt`**
  * **Rol:** Constructor y emisor de notificaciones.
  * **Responsabilidad:** Crea el canal de notificaciones (`DEFAULT_CHANNEL_ID`) y construye la notificación mediante `NotificationCompat.Builder`, configurando el `PendingIntent` que abre `MainActivity` al pulsar el aviso.
* **`NotificationPermissionHelper.kt`**
  * **Rol:** Utilidad de comprobación de permisos.
  * **Responsabilidad:** Evalúa si el permiso `POST_NOTIFICATIONS` está concedido en Android 13+ (API 33+), devolviendo `true` automáticamente en versiones anteriores.
* **`ExactAlarmPermissionHelper.kt`**
  * **Rol:** Utilidad de acceso especial a alarmas exactas.
  * **Responsabilidad:** Comprueba con `AlarmManager.canScheduleExactAlarms()` si la app puede programar alarmas exactas en Android 12+ (API 31+) y abre los ajustes del sistema mediante `Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM` cuando el usuario debe concederlo.

### Componentes Auxiliares / Prescindibles
* **`MedicationReminderExample.kt`** *(Solo pruebas)*
  * **Estado:** No debe incluirse en producción. Contiene el composable `TestReminder` utilizado durante el desarrollo para validar el disparo a 5 segundos y el flujo de solicitud del permiso `POST_NOTIFICATIONS` en Compose.

---

## 3. Guía de Uso

### Programar un Recordatorio (Capas de Lógica / Datos)

Desde un `ViewModel`, caso de uso o repositorio (donde no hay interacción directa con la UI):

```kotlin
MedicationReminderApi.scheduleNotification(
    context = applicationContext,
    title = "Ibuprofeno 600 mg",
    message = "Toma programada de las 14:00",
    triggerAtMillis = targetTimestampMillis,
    requestCode = intakeId.toInt()
)
```

`scheduleNotification` devuelve `true` si la alarma se programó como exacta y `false` si se usó el respaldo inexacto. Ese resultado permite a la capa de presentación saber si debe solicitar el acceso especial y volver a programar el recordatorio.

> **Nota sobre `requestCode`:** Se recomienda utilizar el identificador único del registro de la toma o del horario en la base de datos (Room). Si se programa una alarma con un `requestCode` ya existente, el sistema sobrescribirá la alarma anterior automáticamente.

### Cancelar un Recordatorio

Cuando se elimina un tratamiento, se desactiva un horario o se marca una toma como completada antes de tiempo:

```kotlin
MedicationReminderApi.cancelNotification(
    context = applicationContext,
    requestCode = intakeId.toInt()
)
```

### Gestión de Permisos en la Interfaz (Jetpack Compose)

La solicitud de permisos en tiempo de ejecución (`POST_NOTIFICATIONS`) está desacoplada de la programación de alarmas y debe gestionarse en la capa de presentación antes de activar recordatorios:

```kotlin
val context = LocalContext.current
val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission()
) { isGranted ->
    if (isGranted) {
        // Proceder con la acción que programa el recordatorio
    }
}

// Al pulsar el botón de guardar/activar recordatorio:
if (NotificationPermissionHelper.hasNotificationPermission(context)) {
    // Llamar al ViewModel para guardar y programar
} else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
}
```

---

## 4. Configuración en `AndroidManifest.xml`

Para que el sistema operativo entregue las alarmas y permita mostrar notificaciones, el manifiesto debe incluir los permisos correspondientes y la declaración del receptor:

```xml
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
<uses-permission android:name="android.permission.SCHEDULE_EXACT_ALARM" />

<application ...>
    <receiver
        android:name=".notifications.MedicationReminderReceiver"
        android:exported="false" />
</application>
```

### Acceso a alarmas exactas en tiempo de ejecución

Declarar `SCHEDULE_EXACT_ALARM` no garantiza que el acceso esté concedido. Desde Android 14 (API 34), las apps nuevas que apuntan a SDK 33 o superior lo reciben denegado por defecto. Antes de programar un recordatorio, la pantalla que lo solicite debe comprobar y pedir el acceso:

```kotlin
if (!ExactAlarmPermissionHelper.hasExactAlarmPermission(context)) {
    ExactAlarmPermissionHelper.requestExactAlarmPermission(context)
    return
}
```

`requestExactAlarmPermission` abre los ajustes del sistema. Al volver a la app hay que comprobar de nuevo `hasExactAlarmPermission`, ya que el resultado no se devuelve mediante callback. Si el usuario no concede el acceso, `MedicationAlarmScheduler` continúa funcionando con alarmas inexactas mediante `setAndAllowWhileIdle()`.

---

## 5. Consideraciones Futuras (Hoja de Ruta)

* **Persistencia tras Reinicio (`BOOT_COMPLETED`):** `AlarmManager` elimina todas las alarmas programadas cuando el dispositivo se apaga o reinicia. Es necesario implementar un `BroadcastReceiver` que escuche `android.intent.action.BOOT_COMPLETED`, consulte las tomas pendientes futuras en Room y vuelva a invocar `MedicationReminderApi.scheduleNotification(...)`.
* **Iconografía Propia:** Sustituir `android.R.drawable.ic_dialog_info` en `MedicationNotificationHelper` por un recurso vectorial monocromático propio de Medícate (`R.drawable.ic_notification`).
* **Acciones Rápidas en la Notificación:** Añadir botones de acción directa en `NotificationCompat.Builder` (ej. *"Marcar como tomada"* o *"Posponer 10 min"*) gestionados mediante acciones específicas en el `BroadcastReceiver`.