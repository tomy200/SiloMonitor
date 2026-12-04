package com.example.silomonitor.model

/** Silo tal como se administra en el servidor (pantalla "Administrar silos"). */
data class SiloAdmin(
    val id: String,
    val granjaId: Int,
    val granjaNombre: String,
    val nombre: String,
    val tipoAlimento: String,
    val capacidadKg: Double,
    val nivelKg: Double,
    val consumoDiarioKg: Double,
    val porcentaje: Double,
    val estado: EstadoSilo
)

data class GranjaOpcion(val id: Int, val nombre: String)

/** Datos que se envían al crear o editar un silo (ya validados y convertidos a números). */
data class DatosSilo(
    val id: String,
    val granjaId: Int,
    val nombre: String,
    val tipoAlimento: String,
    val capacidadKg: Double,
    val nivelKg: Double,
    val consumoDiarioKg: Double
)

data class FormularioSiloErrores(
    val codigo: String? = null,
    val granja: String? = null,
    val nombre: String? = null,
    val tipoAlimento: String? = null,
    val capacidad: String? = null,
    val nivel: String? = null,
    val consumo: String? = null
) {
    val tieneErrores: Boolean
        get() = listOf(codigo, granja, nombre, tipoAlimento, capacidad, nivel, consumo).any { it != null }
}

/** Formulario de crear/editar. En edición el código, la granja y el nivel no se cambian. */
data class FormularioSilo(
    val esNuevo: Boolean = true,
    val codigo: String = "",
    val granjaId: Int? = null,
    val nombre: String = "",
    val tipoAlimento: String = "",
    val capacidad: String = "",
    val nivel: String = "",
    val consumo: String = "",
    val nivelActualKg: Double = 0.0,
    val errores: FormularioSiloErrores = FormularioSiloErrores(),
    val guardando: Boolean = false,
    val errorGeneral: String? = null
)

data class AdministrarSilosUiState(
    val cargando: Boolean = true,
    val error: String? = null,
    val silos: List<SiloAdmin> = emptyList(),
    val granjas: List<GranjaOpcion> = emptyList(),
    /** null = formulario cerrado. */
    val formulario: FormularioSilo? = null,
    /** Silo que espera confirmación para eliminarse. */
    val siloAEliminar: SiloAdmin? = null,
    val eliminando: Boolean = false
)
