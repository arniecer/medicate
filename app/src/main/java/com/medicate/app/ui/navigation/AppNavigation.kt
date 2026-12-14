package com.medicate.app.ui.navigation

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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.medicate.app.data.repository.AppRepositorio
import com.medicate.app.R
import com.medicate.app.ui.components.PlaceholderScreen
import com.medicate.app.ui.screens.copias.BackupRoute
import com.medicate.app.ui.screens.detallemedicamento.MedicationDetailRoute
import com.medicate.app.ui.screens.historial.CalendarRoute
import com.medicate.app.ui.screens.inicio.HomeRoute
import com.medicate.app.ui.screens.inventario.InventoryRoute
import com.medicate.app.ui.screens.renovaciones.RenewalsRoute
import com.medicate.app.ui.screens.tratamientos.AddMedicationRoute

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

private val medicationArgs = listOf(
    navArgument(Routes.MEDICATION_ID) { type = NavType.LongType }
)

@Composable
// Los destinos reciben desde aquí los repositorios para sus futuros ViewModels.
fun AppNavigation(appRepositorio: AppRepositorio) {
    val nav = rememberNavController()
    val backStackEntry by nav.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val profileId = backStackEntry?.arguments?.getLong(Routes.PROFILE_ID)
    val showBottonBar = profileId != null && tabs.any { it.route == currentRoute }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (showBottonBar && profileId != null) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                nav.navigate(tab.destination(profileId)){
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
            composable(Routes.PROFILES){
                PlaceholderScreen(
                    title = "Perfiles",
                    buttonText = "Entra con perfil de prueba (id 1)",
                    onButtonClick = {
                        nav.navigate(Routes.home(1)) { launchSingleTop = true }
                    }
                )
            }

            composable(Routes.HOME, arguments = profileArgs) { entry ->
                val profileId = requireNotNull(entry.arguments).getLong(Routes.PROFILE_ID)
                HomeRoute(profileId)
            }
            composable(Routes.CALENDAR, arguments = profileArgs) { entry ->
                val profileId = requireNotNull(entry.arguments).getLong(Routes.PROFILE_ID)
                CalendarRoute(profileId)
            }
            composable(Routes.INVENTORY, arguments = profileArgs) { entry ->
                val profileId = requireNotNull(entry.arguments).getLong(Routes.PROFILE_ID)
                InventoryRoute(
                    profileId = profileId,
                    onOpenMedication = { id -> nav.navigate(Routes.medication(id)) }
                )
            }
            composable(Routes.ALERTS, arguments = profileArgs) { entry ->
                val profileId = requireNotNull(entry.arguments).getLong(Routes.PROFILE_ID)
                RenewalsRoute(profileId)
            }

            // Pantallas a las que se llega desde otra (sin barra inferior)
            composable(Routes.MEDICATION, arguments = medicationArgs) { entry ->
                val medicationId = requireNotNull(entry.arguments).getLong(Routes.MEDICATION_ID)
                MedicationDetailRoute(
                    medicationId = medicationId,
                    onBack = { nav.popBackStack() },
                    onEdit = { /* pendiente: abrir el formulario en modo edición */ }
                )
            }
            composable(Routes.ADD_MEDICATION, arguments = profileArgs) { entry ->
                val profileId = requireNotNull(entry.arguments).getLong(Routes.PROFILE_ID)
                AddMedicationRoute(
                    profileId = profileId,
                    onSaved = { nav.popBackStack() }
                )
            }
            composable(Routes.BACKUP) {
                BackupRoute()
            }
        }
    }
}