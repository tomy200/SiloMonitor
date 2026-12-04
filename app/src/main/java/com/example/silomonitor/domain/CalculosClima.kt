package com.example.silomonitor.domain

/**
 * Reglas para interpretar el clima de la granja.
 * El alimento almacenado se daña con humedad alta (hongos) y con calor (se acelera su deterioro).
 */
object CalculosClima {

    const val HUMEDAD_ALTA = 80
    const val TEMPERATURA_ALTA = 30.0

    /** Ubicación de cada granja (comunas del caso: Melipilla, San Pedro y Alhué). */
    private val coordenadas = mapOf(
        1 to (-33.6891 to -71.2153), // Granja El Peumo · Melipilla
        2 to (-33.8941 to -71.4611), // Granja Santa Elena · San Pedro
        3 to (-34.0350 to -71.0967)  // Granja Los Aromos · Alhué
    )

    fun coordenadas(granjaId: Int): Pair<Double, Double>? = coordenadas[granjaId]

    /** Recomendación para el cuidado del alimento, o null si el clima no es un riesgo. */
    fun recomendacion(temperaturaC: Double, humedadPct: Int, precipitacionMm: Double): String? = when {
        precipitacionMm > 0.0 -> "Está lloviendo: revisa que las tapas del silo estén cerradas para que no entre agua."
        humedadPct >= HUMEDAD_ALTA -> "Humedad alta: riesgo de hongos en el alimento. Revisa sellos y ventilación del silo."
        temperaturaC >= TEMPERATURA_ALTA -> "Calor alto: el alimento se deteriora más rápido. Prioriza su consumo."
        else -> null
    }

    /** Descripción del código de clima WMO que entrega Open-Meteo. */
    fun descripcion(codigo: Int): String = when (codigo) {
        0 -> "Despejado"
        1, 2 -> "Parcialmente nublado"
        3 -> "Nublado"
        45, 48 -> "Neblina"
        in 51..57 -> "Llovizna"
        in 61..67, in 80..82 -> "Lluvia"
        in 71..77, 85, 86 -> "Nieve"
        in 95..99 -> "Tormenta"
        else -> "Sin información"
    }
}
