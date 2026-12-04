package com.example.silomonitor.data.remote.dto

import com.google.gson.annotations.SerializedName

/** Respuesta de la API externa Open-Meteo (solo los campos que usamos). */
data class ClimaRespuestaDto(
    val latitude: Double,
    val longitude: Double,
    val current: ClimaActualDto?
)

data class ClimaActualDto(
    val time: String,
    @SerializedName("temperature_2m") val temperatura: Double,
    @SerializedName("relative_humidity_2m") val humedad: Int,
    val precipitation: Double,
    @SerializedName("weather_code") val codigoClima: Int,
    @SerializedName("wind_speed_10m") val viento: Double
)
