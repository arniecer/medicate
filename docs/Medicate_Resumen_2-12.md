# Medícate — Resumen del estado del proyecto (2-12)

**Medícate** es una app Android (Kotlin + Compose) de 2.º DAM para organizar medicamentos y tomas por perfiles. Hoy es un esqueleto MVVM: la capa Room está bastante hecha; la UI y el resto de capas están casi vacías.

## Qué es y stack

App de un solo módulo (`:app`, `com.medicate.app`) con:

- Jetpack Compose + Material 3
- Navigation Compose
- Room (esquema + DAOs)
- Dependencias ya añadidas pero **sin código**: ViewModel, DataStore, Retrofit (CIMA/AEMPS), Coroutines

`minSdk 26`, `targetSdk 37`.

## Arquitectura prevista vs realidad

Diseño documentado en `ARQUITECTURA.md`:

```
UI (Compose) → ViewModel → Repository → Room / Retrofit
                              ↓
                     DataStore / AlarmManager
```

**Ahora mismo solo hay UI de navegación + modelo local Room.** No hay ViewModels, repositorios, API remota, DataStore ni notificaciones. `AppDatabase` está definida pero **no se instancia** en runtime (no hay `Room.databaseBuilder`).

## Modelo de datos (lo más completo)

7 entidades y 7 DAOs con CRUD y consultas `Flow`:

| Entidad | Rol |
| --- | --- |
| `Perfil` | Usuario/persona local |
| `Medicamento` | Catálogo (nombre, principio activo, CIMA, prospecto…) |
| `Tratamiento` | Medicamento asignado a un perfil (fechas, activo) |
| `Horario` | Hora/días/dosis de un tratamiento |
| `Toma` | Instancia programada (pendiente/tomada/omitida) |
| `Inventario` | Stock por perfil + medicamento |
| `Renovacion` | Aviso de renovación de receta |

Relaciones: **Perfil → Tratamientos / Inventario**; **Tratamiento → Horarios / Renovaciones**; **Horario → Tomas**.

## Qué hace la app al ejecutarse

1. `MainActivity` aplica el tema y monta `AppNavigation`.
2. Arranca en **Perfiles** (`PlaceholderScreen`) con un botón que entra con **perfil hardcodeado id = 1**.
3. Aparece bottom bar con 4 tabs: **Inicio / Calendario / Inventario / Avisos** — todas placeholders.

`AddMedicationScreen` existe (campo nombre + guardar) pero **no está en el grafo de navegación**.

## Implementado vs pendiente

| Área | Estado |
| --- | --- |
| Room (entidades + DAOs + `AppDatabase`) | Hecho |
| Navegación + bottom bar | Hecho (UI vacía) |
| Tema Compose mínimo | Hecho |
| ViewModels / repositorios | Vacío |
| API CIMA (Retrofit) | Solo dependencia |
| DataStore | Solo dependencia |
| Notificaciones / AlarmManager | Vacío |
| Pantallas reales (perfiles, tomas, inventario…) | Carpetas vacías o placeholders |

## Flujos de dominio previstos (aún no usables)

Perfiles → tratamientos + horarios → generar tomas → marcar tomada/omitida → descontar inventario → avisos de stock/renovación → enriquecimiento vía CIMA.

---

**Resumen:** el dominio local (tablas y consultas Room) está bien planteado; la app ejecutable es un **shell de navegación con placeholders**. El siguiente paso lógico sería instanciar Room, crear repositorios/ViewModels y sustituir los placeholders por pantallas reales.
