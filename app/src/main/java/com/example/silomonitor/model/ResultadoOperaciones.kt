package com.example.silomonitor.model

/** Punto del gráfico de historial de nivel. */
data class PuntoNivel(val fecha: Long, val porcentaje: Float)

/** Resultado de registrar un movimiento: permite informar si cambió el estado del silo. */
data class ResultadoMovimiento(
    val estadoAnterior: EstadoSilo,
    val estadoNuevo: EstadoSilo,
    val porcentajeNuevo: Double,
    val alertaGenerada: Boolean,
    /** true = también quedó en el microservicio; false = sin conexión, solo en el teléfono; null = modo simulado. */
    val enviadoAlServidor: Boolean? = null
)

/** Resultado de sincronizar con el sistema de monitoreo (microservicio o API simulada). */
data class ResultadoSincronizacion(
    val silosActualizados: Int,
    val alertasNuevas: Int,
    val desdeServidor: Boolean = false
)
