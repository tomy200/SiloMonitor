package com.example.silomonitor.data.remote

import com.example.silomonitor.data.remote.dto.EstadoServicioDto
import com.example.silomonitor.data.remote.dto.GranjaRemotaDto
import com.example.silomonitor.data.remote.dto.SiloCrearDto
import com.example.silomonitor.data.remote.dto.SiloEditarDto
import com.example.silomonitor.data.remote.dto.SiloRemotoDto
import com.example.silomonitor.data.remote.dto.MovimientoRequestDto
import com.example.silomonitor.data.remote.dto.MovimientoRespuestaDto
import com.example.silomonitor.model.TipoMovimiento
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException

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
        if (!respuesta.isSuccessful) throw ErroresRemotos.traducir(HttpException(respuesta))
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

    /** Ejecuta la llamada con el manejo de errores común (ver ErroresRemotos). */
    private suspend fun <T> llamar(urlBase: String, bloque: suspend SilosApiService.() -> T): T =
        ErroresRemotos.llamar(urlBase) { crearServicio(urlBase).bloque() }
}
