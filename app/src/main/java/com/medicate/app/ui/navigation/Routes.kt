package com.medicate.app.ui.navigation

object Routes {
    const val PROFILE_ID = "profileId"

    const val  PROFILES = "profiles"
    const val PERFIL_NUEVO = "perfil/nuevo"
    const val PERFIL_A_EDITAR_ID = "perfilAEditarId"
    const val PERFIL_EDITAR = "perfil/editar/{$PERFIL_A_EDITAR_ID}"
    fun editarPerfil(perfilId: Long) = "perfil/editar/$perfilId"

    const val HOME = "home/{$PROFILE_ID}"
    const val CALENDAR = "calendar/{$PROFILE_ID}"
    const val INVENTORY = "inventory/{$PROFILE_ID}"
    const val ALERTS = "alerts/{$PROFILE_ID}"

    fun home(profileId: Long) = "home/$profileId"
    fun calendar(profileId: Long) = "calendar/$profileId"
    fun inventory(profileId: Long) = "inventory/$profileId"
    fun alerts(profileId: Long) = "alerts/$profileId"

    const val MEDICATION_ID = "medicationId"
    const val TREATMENT_ID = "treatmentId"
    const val DETAIL = "detail/{$PROFILE_ID}/{$MEDICATION_ID}"
    const val FORM = "medication/{$PROFILE_ID}/{$MEDICATION_ID}/{$TREATMENT_ID}"
    fun detail(profileId: Long, medicationId: Long) = "detail/$profileId/$medicationId"
    fun form(profileId: Long, medicationId: Long = 0, treatmentId: Long = 0) = "medication/$profileId/$medicationId/$treatmentId"
}
