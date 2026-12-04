package com.example.silomonitor.data.remote

import com.example.silomonitor.data.remote.dto.ErrorRemotoDto
import com.example.silomonitor.data.remote.dto.EstadoServicioDto
import com.example.silomonitor.data.remote.dto.GranjaRemotaDto
import com.example.silomonitor.data.remote.dto.SiloCrearDto
import com.example.silomonitor.data.remote.dto.SiloEditarDto
import com.example.silomonitor.data.remote.dto.SiloRemotoDto
import com.example.silomonitor.data.remote.dto.MovimientoRequestDto
import com.example.silomonitor.data.remote.dto.MovimientoRespuestaDto
import com.example.silomonitor.model.TipoMovimiento
import com.google.gson.Gson
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import java.io.IOException

/** El servidor respondió, pero rechazó la petición (por ejemplo 400, 404 o 422). */
class ServidorRechazoException(mensaje: String, val codigo: Int) : Exception(mensaje)

/**
 * Cliente del microservicio silos-service (sistema de monitoreo real).
 * Traduce las respuestas del servidor a los modelos de la app y los errores HTTP
 * a mensajes que el usuario entiende.
 *
 * @param crearServicio recibe la URL base y entrega la interfaz Retrofit.
 * Se recibe como parámetro para poder reemplazarla por un simulacro (MockK) en las pruebas.
 */
class MonitoreoRemoto(
    private val crearServicio: (String) -> SilosApiService = RetrofitInstance::silos
) {

    suspend fun probarConexion(urlBase: String): Result<EstadoServicioDto> =
        runCatching { llamar(urlBase) { estado() } }.onFailure { if (it is CancellationException) throw it }

    /** GET /api/silos convertido al formato de lecturas que usa el repositorio. */
    suspend fun obtenerLecturas(urlBase: String): List<LecturaSiloDto> =
        llamar(urlBase) { obtenerSilos() }.map { silo ->
            LecturaSiloDto(
                siloId = silo.id,
                nivelKg = silo.nivelKg,
                fechaLectura = silo.ultimaActualizacion
            )
        }

    // ---------------------------- CRUD de silos ----------------------------

    suspend fun listarSilos(urlBase: String): List<SiloRemotoDto> = llamar(urlBase) { obtenerSilos() }

    suspend fun listarGranjas(urlBase: String): List<GranjaRemotaDto> = llamar(urlBase) { obtenerGranjas() }

    suspend fun crearSilo(urlBase: String, silo: SiloCrearDto): SiloRemotoDto = llamar(urlBase) { crearSilo(silo) }

    suspend fun actualizarSilo(urlBase: String, siloId: String, cambios: SiloEditarDto): SiloRemotoDto =
        llamar(urlBase) { actualizarSilo(siloId, cambios) }

    suspend fun eliminarSilo(urlBase: String, siloId: String) {
        val respuesta = llamar(urlBase) { eliminarSilo(siloId) }
        if (!respuesta.isSuccessful) throw HttpException(respuesta).let { ServidorRechazoException(leerMensaje(it), it.code()) }
    }

    /** POST /api/silos/{id}/movimientos */
    suspend fun enviarMovimiento(
        urlBase: String,
        siloId: String,
        tipo: TipoMovimiento,
        cantidadKg: Double,
        observacion: String,
        usuario: String
    ): MovimientoRespuestaDto = llamar(urlBase) {
        registrarMovimiento(siloId, MovimientoRequestDto(tipo.name, cantidadKg, observacion, usuario))
    }

    /**
     * Ejecuta la llamada y unifica los errores:
     * - sin red o servidor apagado → IOException con un mensaje claro;
     * - respuesta de error del servidor → ServidorRechazoException con el mensaje que envió Spring Boot.
     */
    private suspend fun <T> llamar(urlBase: String, bloque: suspend SilosApiService.() -> T): T {
        try {
            return crearServicio(urlBase).bloque()
        } catch (e: HttpException) {
            throw ServidorRechazoException(leerMensaje(e), e.code())
        } catch (e: IOException) {
            throw IOException("No se pudo conectar con el servidor ($urlBase)", e)
        }
    }

    private fun leerMensaje(e: HttpException): String {
        val cuerpo = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        val error = runCatching { gson.fromJson(cuerpo, ErrorRemotoDto::class.java) }.getOrNull()
        return error?.errores?.values?.firstOrNull()
            ?: error?.mensaje
            ?: "El servidor respondió con error ${e.code()}"
    }

    private companion object {
        val gson = Gson()
    }
}
