package com.example.silomonitor.data.remote

import com.example.silomonitor.data.remote.dto.EstadoServicioDto
import com.example.silomonitor.data.remote.dto.GranjaRemotaDto
import com.example.silomonitor.data.remote.dto.SiloCrearDto
import com.example.silomonitor.data.remote.dto.SiloEditarDto
import com.example.silomonitor.data.remote.dto.MovimientoRequestDto
import com.example.silomonitor.data.remote.dto.MovimientoRespuestaDto
import com.example.silomonitor.data.remote.dto.SiloRemotoDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * Endpoints del microservicio Spring Boot silos-service que usa la app.
 * Retrofit genera la implementación de esta interfaz.
 */
interface SilosApiService {

    /** Comprueba que el microservicio esté funcionando. */
    @GET("api/estado")
    suspend fun estado(): EstadoServicioDto

    /** Lecturas actuales de todos los silos (nivel según los sensores). */
    @GET("api/silos")
    suspend fun obtenerSilos(): List<SiloRemotoDto>

    // ---------- CRUD de silos (pantalla "Administrar silos") ----------

    @GET("api/granjas")
    suspend fun obtenerGranjas(): List<GranjaRemotaDto>

    /** Create: crea un silo nuevo. */
    @POST("api/silos")
    suspend fun crearSilo(@Body silo: SiloCrearDto): SiloRemotoDto

    /** Update: edita nombre, alimento, capacidad y consumo. */
    @PUT("api/silos/{id}")
    suspend fun actualizarSilo(@Path("id") siloId: String, @Body cambios: SiloEditarDto): SiloRemotoDto

    /** Delete: elimina el silo (responde 204 sin cuerpo). */
    @DELETE("api/silos/{id}")
    suspend fun eliminarSilo(@Path("id") siloId: String): Response<Unit>

    // ---------- Movimientos ----------

    /** Registra una carga, descarga o consumo en el servidor. */
    @POST("api/silos/{id}/movimientos")
    suspend fun registrarMovimiento(
        @Path("id") siloId: String,
        @Body movimiento: MovimientoRequestDto
    ): MovimientoRespuestaDto
}
