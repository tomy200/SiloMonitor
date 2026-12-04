package com.example.silomonitor.model

/** Clima actual de una granja (modelo de la app, independiente del JSON de la API). */
data class ClimaGranja(
    val granjaId: Int,
    val temperaturaC: Double,
    val humedadPct: Int,
    val precipitacionMm: Double,
    val vientoKmh: Double,
    val descripcion: String,
    val recomendacion: String?,
    val hora: String
)

/** Estados de la tarjeta de clima: cargando, con datos o con error. */
sealed interface ClimaUiState {
    data object Cargando : ClimaUiState
    data class Exito(val clima: ClimaGranja) : ClimaUiState
    data class Error(val mensaje: String) : ClimaUiState
}
