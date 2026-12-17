package com.example.silomonitor.domain.errores

/**
 * Jerarquía de excepciones propias de SiloMonitor (herencia).
 * Todas tienen un [titulo] distinto (polimorfismo) y un mensaje listo para mostrar al usuario,
 * así la pantalla puede atraparlas con un solo catch (e: SiloMonitorException).
 */
abstract class SiloMonitorException(mensaje: String, causa: Throwable? = null) : Exception(mensaje, causa) {
    /** Título corto del tipo de error; cada subclase entrega el suyo. */
    abstract val titulo: String
}

/** Un dato es válido en formato pero rompe una regla del negocio (por ejemplo, superar la capacidad). */
class ReglaNegocioException(mensaje: String) : SiloMonitorException(mensaje) {
    override val titulo = "Regla de negocio"
}

/** El microservicio respondió, pero rechazó la petición (400, 404, 409, 422…). */
class ServidorRechazoException(mensaje: String, val codigo: Int) : SiloMonitorException(mensaje) {
    override val titulo = "El servidor rechazó la operación ($codigo)"
}

/** El inicio de sesión o el registro no se pudo completar (credenciales o datos inválidos). */
class AutenticacionException(mensaje: String) : SiloMonitorException(mensaje) {
    override val titulo = "Autenticación"
}
