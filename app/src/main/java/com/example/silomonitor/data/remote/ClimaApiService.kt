package com.example.silomonitor.data.remote

import com.example.silomonitor.data.remote.dto.ClimaRespuestaDto
import retrofit2.http.GET
import retrofit2.http.Query

/** API externa de clima Open-Meteo (gratuita y sin clave): https://open-meteo.com */
interface ClimaApiService {

    @GET("v1/forecast")
    suspend fun obtenerClimaActual(
        @Query("latitude") latitud: Double,
        @Query("longitude") longitud: Double,
        @Query("current") campos: String = CAMPOS_ACTUALES,
        @Query("timezone") zonaHoraria: String = "America/Santiago"
    ): ClimaRespuestaDto

    companion object {
        const val URL_BASE = "https://api.open-meteo.com/"
        const val CAMPOS_ACTUALES =
            "temperature_2m,relative_humidity_2m,precipitation,weather_code,wind_speed_10m"
    }
}
