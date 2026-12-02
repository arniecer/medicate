package com.medicate.app.ui.screens.inicio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.medicate.app.viewmodel.HomeViewModel

@Composable
fun HomeRoute(profileId: Long){
    val vm: HomeViewModel = viewModel(
        key = "home-$profileId",
        factory = viewModelFactory { initializer { HomeViewModel(profileId) } }
    )
    val day by vm.day.collectAsStateWithLifecycle()
    val doses by vm.doses.collectAsStateWithLifecycle()

    HomeScreen(
        profileName = "Perfil $profileId", // Temporal: vendrá de Room
        selectedDay = day,
        doses = doses,
        onDayChange = vm::selectDay,
        onToggleDose = vm::toggleDose,
        onSettings = {/* TODO */}
    )
}