package com.example.silomonitor.domain.movimientos

import com.example.silomonitor.domain.errores.ReglaNegocioException
import com.example.silomonitor.model.TipoMovimiento
import com.example.silomonitor.util.Formatos

/**
 * POO: clase base ABSTRACTA de las reglas de un movimiento de alimento.
 *
 * - Herencia: ReglaCarga hereda directo de esta clase; ReglaDescarga y ReglaConsumo heredan
 *   de ReglaSalida (que a su vez hereda de esta), porque ambas restan alimento.
 * - Polimorfismo: el resto de la app solo usa el tipo ReglaMovimiento. Al llamar aplicar(),
 *   maximoPermitido() o validar(), se ejecuta la versión de la subclase que corresponde,
 *   sin preguntar con if/when de qué tipo es.
 */
abstract class ReglaMovimiento(val tipo: TipoMovimiento) {

    /** Nivel del silo después del movimiento. Cada subclase decide si suma o resta. */
    abstract fun aplicar(nivelActualKg: Double, cantidadKg: Double): Double

    /** Máximo de kilos que se pueden mover con este tipo de movimiento. */
    abstract fun maximoPermitido(nivelActualKg: Double, capacidadKg: Double): Double

    /** Mensaje que se muestra cuando la cantidad supera el máximo. */
    protected abstract fun mensajeExceso(maximoKg: Double): String

    /** Si el movimiento exige escribir el motivo. Por defecto no; la descarga lo sobrescribe. */
    open val exigeObservacion: Boolean = false

    /**
     * Valida la cantidad (método plantilla): la estructura es la misma para todos los tipos,
     * pero el máximo y el mensaje los aporta cada subclase.
     * @return el mensaje de error, o null si la cantidad es válida.
     */
    fun validar(cantidadKg: Double, nivelActualKg: Double, capacidadKg: Double): String? {
        if (cantidadKg <= 0.0) return "La cantidad debe ser mayor a 0"
        val maximo = maximoPermitido(nivelActualKg, capacidadKg).coerceAtLeast(0.0)
        return if (cantidadKg > maximo) mensajeExceso(maximo) else null
    }

    /** Igual que validar(), pero lanza una excepción de negocio (la usa el repositorio). */
    fun verificar(cantidadKg: Double, nivelActualKg: Double, capacidadKg: Double) {
        validar(cantidadKg, nivelActualKg, capacidadKg)?.let { throw ReglaNegocioException(it) }
    }

    companion object {
        /** Entrega la regla que corresponde a cada tipo. */
        fun para(tipo: TipoMovimiento): ReglaMovimiento = when (tipo) {
            TipoMovimiento.CARGA -> ReglaCarga
            TipoMovimiento.DESCARGA -> ReglaDescarga
            TipoMovimiento.CONSUMO -> ReglaConsumo
        }
    }
}

/** Carga: suma alimento y no puede superar la capacidad libre del silo. */
object ReglaCarga : ReglaMovimiento(TipoMovimiento.CARGA) {
    override fun aplicar(nivelActualKg: Double, cantidadKg: Double) = nivelActualKg + cantidadKg
    override fun maximoPermitido(nivelActualKg: Double, capacidadKg: Double) = capacidadKg - nivelActualKg
    override fun mensajeExceso(maximoKg: Double) = "Supera la capacidad libre del silo (máx. ${Formatos.kg(maximoKg)})"
}

/** Clase intermedia (también abstracta): toda salida resta alimento y no puede superar lo disponible. */
abstract class ReglaSalida(tipo: TipoMovimiento) : ReglaMovimiento(tipo) {
    override fun aplicar(nivelActualKg: Double, cantidadKg: Double) = nivelActualKg - cantidadKg
    override fun maximoPermitido(nivelActualKg: Double, capacidadKg: Double) = nivelActualKg
    override fun mensajeExceso(maximoKg: Double) = "Supera el alimento disponible (máx. ${Formatos.kg(maximoKg)})"
}

/** Descarga: es una salida, pero además exige indicar el motivo (sobrescribe exigeObservacion). */
object ReglaDescarga : ReglaSalida(TipoMovimiento.DESCARGA) {
    override val exigeObservacion: Boolean = true
}

/** Consumo: alimento entregado a los animales; usa la regla de salida tal cual. */
object ReglaConsumo : ReglaSalida(TipoMovimiento.CONSUMO)
