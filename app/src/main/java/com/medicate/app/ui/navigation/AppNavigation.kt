package com.medicate.app.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.medicate.app.viewmodel.PerfilesViewModel
import com.medicate.app.ui.screens.perfiles.DialogoAjustesPerfil
import com.medicate.app.ui.screens.perfiles.FormularioPerfil
import com.medicate.app.ui.screens.perfiles.PantallaPerfiles
import com.medicate.app.ui.screens.inventario.InventoryRoute
import com.medicate.app.ui.screens.renovaciones.RenewalsRoute
import com.medicate.app.ui.screens.detallemedicamento.MedicationDetailRoute
import com.medicate.app.ui.screens.tratamientos.AddMedicationRoute
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.medicate.app.data.repository.AppRepositorio
import com.medicate.app.R
import com.medicate.app.ui.components.EstadoOperacion
import com.medicate.app.ui.screens.inicio.HomeRoute
import com.medicate.app.ui.screens.historial.CalendarRoute

private class Tab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector,
    val destination: (Long) -> String
)

private val tabs = listOf(
    Tab(Routes.HOME, R.string.nav_inicio, Icons.Default.Home, Routes::home),
    Tab(Routes.CALENDAR, R.string.nav_calendario, Icons.Default.DateRange, Routes::calendar),
    Tab(Routes.INVENTORY, R.string.nav_inventario, Icons.Default.ShoppingCart, Routes::inventory),
    Tab(Routes.ALERTS, R.string.nav_avisos, Icons.Default.Notifications, Routes::alerts)
)

private val profileArgs = listOf(
    navArgument(Routes.PROFILE_ID){ type = NavType.LongType }
)

@Composable
// Los destinos reciben desde aquí los repositorios para sus futuros ViewModels.
fun AppNavigation(appRepositorio: AppRepositorio) {
    val nav = rememberNavController()
    val perfilesVm: PerfilesViewModel = viewModel(factory = viewModelFactory { initializer {
        PerfilesViewModel(appRepositorio.perfilRepositorio)
    } })
    val perfiles by perfilesVm.perfiles.collectAsStateWithLifecycle()
    var ajustes by rememberSaveable { mutableStateOf(false) }
    val backStackEntry by nav.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val perfilActivoId = backStackEntry?.arguments?.getLong(Routes.PROFILE_ID)
    val mostrarBarra = tabs.any { it.route == currentRoute }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (mostrarBarra && perfilActivoId != null) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                nav.navigate(tab.destination(perfilActivoId)){
                                    popUpTo(Routes.PROFILES)
                                    launchSingleTop = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = null)},
                            label = { Text(stringResource(tab.labelRes)) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.PROFILES,
            modifier = Modifier.padding(padding)
        ){
            composable(Routes.PROFILES) {
                PantallaPerfiles(
                    vm = perfilesVm,
                    alSeleccionar = { id -> nav.navigate(Routes.home(id)) { launchSingleTop = true } },
                    alCrear = { nav.navigate(Routes.PERFIL_NUEVO) { launchSingleTop = true } },
                    alEditar = { id -> nav.navigate(Routes.editarPerfil(id)) { launchSingleTop = true } }
                )
            }
            composable(Routes.PERFIL_NUEVO) {
                FormularioPerfil(perfilesVm, perfil = null, alVolver = { nav.popBackStack() })
            }
            composable(
                route = Routes.PERFIL_EDITAR,
                arguments = listOf(navArgument(Routes.PERFIL_A_EDITAR_ID) { type = NavType.LongType })
            ) { entrada ->
                val perfilId = requireNotNull(entrada.arguments).getLong(Routes.PERFIL_A_EDITAR_ID)
                val perfil = perfiles.find { it.id == perfilId }
                if (perfil != null) {
                    FormularioPerfil(perfilesVm, perfil, alVolver = { nav.popBackStack() })
                } else {
                    val cargando by perfilesVm.cargando.collectAsStateWithLifecycle()
                    val error by perfilesVm.error.collectAsStateWithLifecycle()
                    Column(Modifier.padding(24.dp)) {
                        EstadoOperacion(cargando, error)
                        if (!cargando && error == null) Text("Este perfil ya no está disponible.")
                        TextButton(onClick = { nav.popBackStack() }) { Text("Volver") }
                    }
                }
            }

            composable(Routes.HOME, arguments = profileArgs) { entry ->
                val profileId = requireNotNull(entry.arguments).getLong(Routes.PROFILE_ID)
                HomeRoute(profileId, appRepositorio) { ajustes = true }
            }
            composable(Routes.CALENDAR, arguments = profileArgs) { entry ->
                val profileId = requireNotNull(entry.arguments).getLong(Routes.PROFILE_ID)
                CalendarRoute(profileId, appRepositorio)
            }
            composable(Routes.INVENTORY, arguments = profileArgs) { entry ->
                val id = requireNotNull(entry.arguments).getLong(Routes.PROFILE_ID)
                InventoryRoute(id, appRepositorio, { nav.navigate(Routes.detail(id, it)) }, { nav.navigate(Routes.form(id)) })
            }
            composable(Routes.ALERTS, arguments = profileArgs) { entry ->
                RenewalsRoute(requireNotNull(entry.arguments).getLong(Routes.PROFILE_ID), appRepositorio)
            }
            composable(Routes.DETAIL, arguments = profileArgs + navArgument(Routes.MEDICATION_ID) { type = NavType.LongType }) { entry ->
                val args = requireNotNull(entry.arguments)
                val perfil = args.getLong(Routes.PROFILE_ID)
                val medicamento = args.getLong(Routes.MEDICATION_ID)
                MedicationDetailRoute(perfil, medicamento, appRepositorio, { nav.popBackStack() },
                    { tratamiento -> nav.navigate(Routes.form(perfil, medicamento, tratamiento)) })
            }
            composable(Routes.FORM, arguments = profileArgs + listOf(
                navArgument(Routes.MEDICATION_ID) { type = NavType.LongType },
                navArgument(Routes.TREATMENT_ID) { type = NavType.LongType }
            )) { entry ->
                val args = requireNotNull(entry.arguments)
                val perfil = args.getLong(Routes.PROFILE_ID)
                val medicamento = args.getLong(Routes.MEDICATION_ID)
                AddMedicationRoute(perfil, medicamento, args.getLong(Routes.TREATMENT_ID), appRepositorio,
                    onSaved = { id ->
                        nav.popBackStack()
                        if (medicamento == 0L) nav.navigate(Routes.detail(perfil, id))
                    }, onBack = { nav.popBackStack() })
            }
        }
    }

    if (ajustes && currentRoute == Routes.HOME) {
        val perfil = perfiles.find { it.id == perfilActivoId }
        if (perfil != null) DialogoAjustesPerfil(perfilesVm, perfil, { ajustes = false }, {
            ajustes = false
            nav.popBackStack(Routes.PROFILES, false)
        })
    }
}
