package com.example.silomonitor.soporte

import android.app.Application
import com.example.silomonitor.ContenedorApp
import com.example.silomonitor.data.preferences.PreferenciasDataStore
import com.example.silomonitor.model.EstadoSilo
import com.example.silomonitor.model.Rol
import com.example.silomonitor.model.Sesion
import com.example.silomonitor.model.SiloItem
import com.example.silomonitor.repository.SiloRepository
import com.example.silomonitor.repository.UsuarioRepository
import com.example.silomonitor.util.Retroalimentacion
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf

/**
 * Dependencias simuladas (MockK) para probar los ViewModels sin Android:
 * el contenedor entrega repositorios y preferencias falsos que cada prueba configura.
 */
class Simulacros(rol: Rol? = Rol.SUPERVISOR) {
    val application: Application = mockk(relaxed = true)
    val retroalimentacion: Retroalimentacion = mockk(relaxed = true)
    val sesion = MutableStateFlow(rol?.let { Sesion("juan@granja.cl", "Juan Pérez", it, recordar = true) })
    val siloRepository: SiloRepository = mockk(relaxed = true)
    val usuarioRepository: UsuarioRepository = mockk(relaxed = true) {
        every { this@mockk.sesion } returns this@Simulacros.sesion
    }
    val preferencias: PreferenciasDataStore = mockk(relaxed = true) {
        every { this@mockk.sesion } returns this@Simulacros.sesion
        every { temaOscuro } returns flowOf(null)
        every { notificacionesActivas } returns flowOf(true)
        every { vibracionActiva } returns flowOf(true)
        every { simularSinConexion } returns flowOf(false)
    }
    val contenedor: ContenedorApp = mockk {
        every { siloRepository } returns this@Simulacros.siloRepository
        every { usuarioRepository } returns this@Simulacros.usuarioRepository
        every { preferencias } returns this@Simulacros.preferencias
        every { retroalimentacion } returns this@Simulacros.retroalimentacion
    }
}

fun siloDePrueba(
    id: String = "P-01",
    nivelKg: Double = 5_000.0,
    capacidadKg: Double = 10_000.0,
    estado: EstadoSilo = EstadoSilo.NORMAL,
    granjaId: Int = 1,
    diasRestantes: Int? = 10
) = SiloItem(
    id = id,
    nombre = "Silo $id",
    granjaId = granjaId,
    granjaNombre = "Granja El Peumo",
    tipoAlimento = "Inicio",
    capacidadKg = capacidadKg,
    nivelKg = nivelKg,
    consumoDiarioKg = 500.0,
    ultimaActualizacion = 0L,
    porcentaje = nivelKg * 100 / capacidadKg,
    estado = estado,
    diasRestantes = diasRestantes
)
