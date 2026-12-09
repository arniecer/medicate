package com.medicate.app.ui.screens.inicio

import java.time.LocalTime

data class DoseUi(
    val id: Long,
    val time: LocalTime,
    val medicationName: String,
    val detail: String,
    val taken: Boolean
)