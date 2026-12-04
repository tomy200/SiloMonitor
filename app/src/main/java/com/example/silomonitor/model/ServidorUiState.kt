package com.example.silomonitor.model

/** Estado de la sección "Servidor (microservicio)" del perfil. */
data class ServidorUiState(
    val usarServidor: Boolean = true,
    val urlGuardada: String = "",
    val urlEditada: String = "",
    val errorUrl: String? = null,
    val probando: Boolean = false,
    /** Resultado de "Probar conexión": true = conectado, false = falló, null = aún no se prueba. */
    val conexionOk: Boolean? = null,
    val mensajePrueba: String? = null
) {
    val hayCambios: Boolean get() = urlEditada.trim() != urlGuardada
}
