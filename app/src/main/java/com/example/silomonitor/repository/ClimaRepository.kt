package com.example.silomonitor.repository

import com.example.silomonitor.data.remote.ClimaApiService
import com.example.silomonitor.domain.CalculosClima
import com.example.silomonitor.model.ClimaGranja
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

/**
 * Obtiene el clima actual de una granja desde la API externa Open-Meteo
 * y lo convierte al modelo de la app, agregando la recomendación para el alimento.
 */
class ClimaRepository(private val api: ClimaApiService) {

    suspend fun obtenerClima(granjaId: Int): Result<ClimaGranja> {
        val (latitud, longitud) = CalculosClima.coordenadas(granjaId)
            ?: return Result.failure(IllegalArgumentException("La granja no tiene ubicación registrada"))
        return try {
            val actual = api.obtenerClimaActual(latitud, longitud).current
                ?: return Result.failure(IllegalStateException("La API no entregó el clima actual"))
            Result.success(
                ClimaGranja(
                    granjaId = granjaId,
                    temperaturaC = actual.temperatura,
                    humedadPct = actual.humedad,
                    precipitacionMm = actual.precipitation,
                    vientoKmh = actual.viento,
                    descripcion = CalculosClima.descripcion(actual.codigoClima),
                    recomendacion = CalculosClima.recomendacion(actual.temperatura, actual.humedad, actual.precipitation),
                    hora = actual.time.substringAfter('T')
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Result.failure(IOException("Sin internet: no se pudo consultar el clima", e))
        } catch (e: HttpException) {
            Result.failure(IllegalStateException("El servicio de clima respondió con error ${e.code()}", e))
        }
    }
}
