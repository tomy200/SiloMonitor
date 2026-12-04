package com.example.silomonitor.data.remote.dto

/*
 * DTOs (objetos de transferencia) del microservicio silos-service.
 * Los nombres de los campos son iguales a los del JSON que entrega Spring Boot,
 * así Gson los convierte automáticamente.
 */

/** Silo tal como lo entrega GET /api/silos. */
data class SiloRemotoDto(
    val id: String,
    val granjaId: Int,
    val granjaNombre: String,
    val nombre: String,
    val tipoAlimento: String,
    val capacidadKg: Double,
    val nivelKg: Double,
    val consumoDiarioKg: Double,
    val porcentaje: Double,
    val estado: String,
    val ultimaActualizacion: Long
)

/** Granja tal como la entrega GET /api/granjas. */
data class GranjaRemotaDto(
    val id: Int,
    val nombre: String,
    val ubicacion: String
)

/** Cuerpo de POST /api/silos (crear un silo). */
data class SiloCrearDto(
    val id: String,
    val granjaId: Int,
    val nombre: String,
    val tipoAlimento: String,
    val capacidadKg: Double,
    val nivelKg: Double,
    val consumoDiarioKg: Double
)

/** Cuerpo de PUT /api/silos/{id} (editar un silo). */
data class SiloEditarDto(
    val nombre: String,
    val tipoAlimento: String,
    val capacidadKg: Double,
    val consumoDiarioKg: Double
)

/** Cuerpo de POST /api/silos/{id}/movimientos. */
data class MovimientoRequestDto(
    val tipo: String,
    val cantidadKg: Double,
    val observacion: String,
    val usuario: String
)

data class MovimientoRemotoDto(
    val id: Long,
    val siloId: String,
    val tipo: String,
    val cantidadKg: Double,
    val nivelResultanteKg: Double,
    val fecha: Long,
    val observacion: String?,
    val usuario: String
)

/** Respuesta de POST /api/silos/{id}/movimientos. */
data class MovimientoRespuestaDto(
    val movimiento: MovimientoRemotoDto,
    val silo: SiloRemotoDto,
    val alertaGenerada: Boolean
)

/** Respuesta de GET /api/estado. */
data class EstadoServicioDto(
    val servicio: String,
    val version: String,
    val estado: String,
    val hora: Long,
    val silos: Long
)

/** Formato de error del microservicio (400, 404, 422). */
data class ErrorRemotoDto(
    val status: Int,
    val mensaje: String?,
    val errores: Map<String, String>?
)
