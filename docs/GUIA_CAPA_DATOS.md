# Guía de la capa de datos

La aplicación sigue este recorrido: pantalla Compose → ViewModel → repositorio → DAO → Room → SQLite. Las pantallas no deben abrir la base de datos ni escribir SQL.

## Organización y funcionamiento

`data/local/entity` contiene las siete tablas. Room utiliza sus anotaciones para crear SQLite al abrir por primera vez `medicate.db`. Las claves foráneas impiden borrar registros utilizados por otras tablas. `data/local/dao` contiene las consultas; KSP comprueba su SQL al compilar. `data/local/relation` contiene resultados relacionados, no tablas. `data/repository` valida los datos y coordina las operaciones.

`AppDatabase.obtenerInstancia(context)` devuelve el Singleton. `AppRepositorio(base)` agrupa seis repositorios que comparten esa base. MainActivity lo inicializa fuera de Compose y lo pasa a `AppNavigation(appRepositorio)`. Los destinos pueden usar ese parámetro para construir sus ViewModels, sin abrir otra base ni crear otro contenedor. No se crean perfiles ni medicamentos automáticamente.

```kotlin
val base = AppDatabase.obtenerInstancia(applicationContext)
val app = AppRepositorio(base)
```

Las escrituras son suspend: deben llamarse desde una corrutina. Los Flow de listas emiten de nuevo cuando cambian las tablas observadas. Las búsquedas puntuales devuelven un objeto o null. Las validaciones producen IllegalArgumentException; los fallos de SQLite se propagan, incluidos los conflictos de claves foráneas. No deben ocultarse como listas vacías.

## Perfil y ViewModel

El ID debe proceder de un perfil guardado y seleccionado. El botón de navegación con ID 1 es un ejemplo visual, no una selección válida para guardar datos. Los compañeros deben sustituirlo por el ID de la lista de perfiles. Los repositorios que modifican datos de un perfil comprueban su pertenencia. `TratamientoRepositorio.buscarPorId(perfilId, id)` y `TomaRepositorio.buscarPorId(perfilId, id)` devuelven null si el registro no pertenece al perfil. `obtenerHorarios(perfilId, tratamientoId)` devuelve una lista vacía en ese caso. Estas firmas sustituyen a las anteriores sin perfil; el catálogo de medicamentos sigue siendo general.

`PerfilesViewModel` muestra cómo recibir un repositorio por constructor, observarlo mediante StateFlow y guardar con viewModelScope. Dentro de un destino de AppNavigation se puede construir desde Compose con una factoría:

```kotlin
val modelo: PerfilesViewModel = viewModel {
    PerfilesViewModel(appRepositorio.perfilRepositorio)
}
val perfiles by modelo.perfiles.collectAsStateWithLifecycle()
// Mostrar perfiles y conservar el id seleccionado en el estado de navegación.
```

Estos ejemplos necesitan los imports de las entidades y repositorios del proyecto, `androidx.lifecycle.viewmodel.compose.viewModel`, `androidx.lifecycle.compose.collectAsStateWithLifecycle` y `androidx.compose.runtime.getValue`.

## Guardar y consultar

El siguiente código se ejecuta dentro de una corrutina, por ejemplo `viewModelScope.launch`. Los nombres de ejemplo no corresponden a pacientes reales.

```kotlin
val perfilId = app.perfilRepositorio.insertar(Perfil(nombre = "Ejemplo"))
val perfiles = app.perfilRepositorio.obtenerTodos() // Flow<List<Perfil>>
val medicamentoId = app.medicamentoRepositorio.insertar(Medicamento(nombre = "Medicamento de ejemplo"))
val tratamientoId = app.tratamientoRepositorio.crearConHorarios(
    Tratamiento(perfilId = perfilId, medicamentoId = medicamentoId, fechaInicio = "2026-12-01"),
    listOf(Horario(tratamientoId = 0, hora = "08:00", diasSemana = "1,2,3,4,5,6,7",
        cantidadPorToma = 1.0, unidad = "comprimido"))
)
app.tomaRepositorio.generarParaPeriodo(perfilId, "2026-12-01", "2026-12-07")
val tomas = app.tomaRepositorio.obtenerDelDiaConMedicamento(perfilId, "2026-12-01")
app.inventarioRepositorio.insertar(Inventario(perfilId = perfilId, medicamentoId = medicamentoId,
    cantidadActual = 10.0, cantidadMinima = 2.0, unidad = "comprimido"))
val inventarios = app.inventarioRepositorio.obtenerConMedicamento(perfilId)
// La cantidad se expresa en la unidad del inventario consultado; no hay conversiones.
app.inventarioRepositorio.incrementarCantidad(perfilId, medicamentoId, 5.0)
val renovacionId = app.renovacionRepositorio.insertar(perfilId,
    Renovacion(tratamientoId = tratamientoId, fechaPrevista = "2026-12-10"))
val pendientes = app.renovacionRepositorio.obtenerPendientes(perfilId)
app.renovacionRepositorio.marcarComoCompletada(perfilId, renovacionId)
```

Para una toma seleccionada, usando su ID real:

```kotlin
val resultado = app.tomaRepositorio.registrarToma(perfilId, tomaId, "2026-12-01", "08:05")
if (resultado.discrepancia != null) {
    // La toma ya está registrada. Informar al usuario para que revise su inventario.
}
```

`registrarToma` ahora devuelve `ResultadoRegistroToma` en lugar de Unit. Una discrepancia puede ser `SinInventario`, `StockInsuficiente` o `UnidadesIncompatibles`. En esos casos no cambia el stock ni se descuenta parcialmente. Repetir el registro produce un error de validación y nunca vuelve a descontar. Omitir tampoco consume stock.

## Operaciones principales

| Repositorio | Funciones y parámetros | Resultado | Errores relevantes |
| --- | --- | --- | --- |
| Perfil | insertar(Perfil), actualizar(Perfil), eliminar(Perfil) | Long al insertar; Unit en el resto | Nombre vacío; referencias al eliminar |
| Perfil | buscarPorId(Long), obtenerTodos() | Perfil?; Flow de perfiles | Error de lectura |
| Medicamento | insertar(Medicamento), actualizar(Medicamento), eliminar(Medicamento) | Long; Unit | Nombre vacío; referencias al eliminar |
| Medicamento | buscarPorId(Long), obtenerTodos(), buscarPorNombre(String) | Medicamento?; Flow de listas | Error de lectura |
| Tratamiento / Toma | buscarPorId(perfilId, id) | Tratamiento? / Toma?; null si no pertenece al perfil | Error de lectura |
| Tratamiento | crearConHorarios(Tratamiento, List<Horario>) | Long | Fechas, pauta o relaciones inválidas |
| Tratamiento | actualizar(perfilId, Tratamiento) | Unit | Perfil ajeno; cambio de identidad o estado; fechas inválidas o cambio de fechas con tomas |
| Tratamiento | agregarHorario(perfilId, Horario), modificarHorario(perfilId, Horario) | Long; Unit | Pauta inválida; tratamiento con tomas |
| Tratamiento | desactivarHorario(perfilId, horarioId), finalizar(perfilId, tratamientoId) | Unit | Perfil ajeno; registro inexistente; inicio futuro al finalizar |
| Tratamiento | obtenerPorPerfil, obtenerActivos, obtenerInactivos, obtenerHistorial (perfilId) | Flow de tratamientos | Error de lectura |
| Tratamiento | obtenerHorarios(perfilId, tratamientoId), obtenerConHorarios(perfilId), obtenerConMedicamento(perfilId) | Flow de listas | Error de lectura |
| Toma | generarParaPeriodo(perfilId, desde, hasta) | Int insertadas | Fechas, perfil o pauta inválidos |
| Toma | registrarToma(perfilId, tomaId, fechaReal, horaReal) | ResultadoRegistroToma | Perfil ajeno, estado no pendiente, datos inválidos; fallos de escritura |
| Toma | omitirToma(perfilId, tomaId) | Unit | Perfil ajeno o estado no pendiente |
| Toma | obtenerPorFecha(perfilId, fecha), obtenerEntreFechas(perfilId, desde, hasta) | Flow de tomas | Error de lectura |
| Toma | obtenerPorPerfil, obtenerPendientes, obtenerRealizadas, obtenerHistorial (perfilId) | Flow de tomas | Error de lectura |
| Toma | obtenerDelDiaConMedicamento(perfilId, fecha), obtenerHistorialConMedicamento(perfilId) | Flow de resultados relacionados | Fecha inválida; error de lectura |
| Inventario | insertar(Inventario) | Long | Cantidades o unidad inválidas; duplicado por perfil y medicamento |
| Inventario | actualizarCantidad, incrementarCantidad, descontarCantidad, actualizarCantidadMinima (perfilId, medicamentoId, cantidad) | Unit | Cantidad inválida, inventario inexistente, stock insuficiente o desbordamiento |
| Inventario | buscarPorPerfilYMedicamento(perfilId, medicamentoId) | Inventario? | Error de lectura |
| Inventario | obtenerPorPerfil, obtenerConStockBajo, obtenerConMedicamento (perfilId) | Flow de listas | Error de lectura |
| Renovacion | insertar(perfilId, Renovacion), actualizar(perfilId, Renovacion), eliminar(perfilId, id) | Long; Unit | Fecha o antelación inválidas; perfil ajeno; registro inexistente |
| Renovacion | buscarPorId(perfilId, id), marcarComoCompletada(perfilId, id) | Renovacion?; Unit | Perfil ajeno; registro inexistente al completar |
| Renovacion | obtenerPorPerfil, obtenerPendientes, obtenerCompletadas, obtenerConMedicamento (perfilId) | Flow de listas | Error de lectura |
| Renovacion | obtenerPorTratamiento(perfilId, tratamientoId), obtenerEntreFechas(perfilId, desde, hasta) | Flow de renovaciones | Intervalo inválido |
| Renovacion | obtenerProximas(perfilId, hoy), obtenerVencidas(perfilId, hoy) | Flow de renovaciones pendientes | Fecha inválida |
| AppRepositorio | Constructor(AppDatabase) y seis propiedades de repositorios | Contenedor | No realiza validaciones de negocio |

Fechas: yyyy-MM-dd; horas: HH:mm; días: 1 a 7 separados por comas sin repeticiones. Las cantidades deben ser finitas y positivas, salvo stock y mínimos, que admiten cero. El stock bajo se detecta comparando cantidadActual <= cantidadMinima. Las próximas renovaciones están dentro de su ventana de antelación y todavía no han vencido; se pasa la fecha actual explícitamente y debe renovarse la consulta al cambiar de día.

## Transacciones y límites pendientes

Crear tratamiento y horarios, registrar una toma, completar una renovación y finalizar un tratamiento utilizan transacciones. Si ocurre un error real, Room revierte todas las escrituras de esa operación. Una discrepancia de inventario no es un error de registro de la toma.

Finalizar conserva tomadas, omitidas y pendientes pasadas. Desactiva los horarios y elimina únicamente pendientes posteriores al minuto actual. Las fechas finales anteriores no se prolongan.

La modificación y adición de horarios solo se permiten mientras el tratamiento no tenga tomas. Modificar pautas con historial y regenerar correctamente sus tomas futuras necesita guardar la vigencia de cada versión de horario. Sin ella, generar un periodo antiguo podría aplicar la pauta nueva y crear duplicados. Se conserva esta limitación sin cambiar el esquema. Actualizar un tratamiento permite modificar instrucciones y, si todavía no tiene tomas, fechas válidas. No permite cambiar su perfil, medicamento ni estado; finalizar es la operación explícita para cerrarlo.

Completar una renovación no repone inventario. Una futura operación conjunta necesita una recepción persistente vinculada mediante una restricción única a la renovación, con cantidad y unidad, y una migración aditiva. El indicador completada no demuestra si se recibieron medicamentos. La reposición independiente actual no es idempotente: confirmar una sola vez cada recepción.

No se ha cambiado el esquema ni la versión de Room. No hay alarmas, notificaciones, integración CIMA ni datos ficticios de inicio.
