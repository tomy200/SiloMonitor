package com.example.silomonitor.model

/** Estado de la sección "Servidor (microservicios)" del perfil: silos-service y usuarios-service. */
data class ServidorUiState(
    val usarServidor: Boolean = true,
    val urlGuardada: String = "",
    val urlEditada: String = "",
    val errorUrl: String? = null,
    val urlUsuariosGuardada: String = "",
    val urlUsuariosEditada: String = "",
    val errorUrlUsuarios: String? = null,
    val probando: Boolean = false,
    /** Resultado de "Probar conexión" de cada servicio: true = conectado, false = falló, null = aún no se prueba. */
    val conexionOk: Boolean? = null,
    val mensajePrueba: String? = null,
    val conexionUsuariosOk: Boolean? = null,
    val mensajePruebaUsuarios: String? = null
) {
    val hayCambios: Boolean
        get() = urlEditada.trim() != urlGuardada || urlUsuariosEditada.trim() != urlUsuariosGuardada
}
