package com.example.silomonitor.data.remote

import com.example.silomonitor.data.remote.dto.ErrorRemotoDto
import com.example.silomonitor.domain.errores.ServidorRechazoException
import com.google.gson.Gson
import retrofit2.HttpException
import java.io.IOException

/**
 * Manejo de errores común a los dos microservicios (silos-service y usuarios-service).
 * Los dos responden los errores con el mismo JSON: {status, mensaje, errores}.
 */
internal object ErroresRemotos {

    private val gson = Gson()

    /**
     * Ejecuta una llamada Retrofit y unifica los errores:
     * - sin red o servidor apagado → IOException con un mensaje claro;
     * - respuesta de error del servidor → ServidorRechazoException con el mensaje que envió Spring Boot.
     */
    suspend fun <T> llamar(urlBase: String, bloque: suspend () -> T): T {
        try {
            return bloque()
        } catch (e: HttpException) {
            throw traducir(e)
        } catch (e: IOException) {
            throw IOException("No se pudo conectar con el servidor ($urlBase)", e)
        }
    }

    /** Lee el JSON de error: primero el error de un campo, luego el mensaje general. */
    fun traducir(e: HttpException): ServidorRechazoException {
        val cuerpo = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        val error = runCatching { gson.fromJson(cuerpo, ErrorRemotoDto::class.java) }.getOrNull()
        val mensaje = error?.errores?.values?.firstOrNull()
            ?: error?.mensaje
            ?: "El servidor respondió con error ${e.code()}"
        return ServidorRechazoException(mensaje, e.code())
    }
}
