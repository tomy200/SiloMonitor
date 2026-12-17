package com.example.silomonitor

import android.content.Context
import com.example.silomonitor.data.local.SiloDatabase
import com.example.silomonitor.data.preferences.PreferenciasDataStore
import com.example.silomonitor.data.remote.ClimaApiService
import com.example.silomonitor.data.remote.MonitoreoRemoto
import com.example.silomonitor.data.remote.RetrofitInstance
import com.example.silomonitor.data.remote.SiloApiSimulada
import com.example.silomonitor.data.remote.UsuariosRemoto
import com.example.silomonitor.repository.AdminSilosRepository
import com.example.silomonitor.repository.ClimaRepository
import com.example.silomonitor.repository.SiloRepository
import com.example.silomonitor.repository.UsuarioRepository
import com.example.silomonitor.util.Retroalimentacion

/**
 * Contenedor de dependencias (inyección manual): crea una sola vez la base de datos,
 * las preferencias y los repositorios, y los comparte con todos los ViewModels.
 */
class ContenedorApp(context: Context) {

    private val appContext = context.applicationContext

    val baseDatos: SiloDatabase by lazy { SiloDatabase.obtener(appContext) }

    val preferencias: PreferenciasDataStore by lazy { PreferenciasDataStore(appContext) }

    private val api: SiloApiSimulada by lazy { SiloApiSimulada() }

    /** Cliente del microservicio Spring Boot usuarios-service (login y registro). */
    val usuariosRemoto: UsuariosRemoto by lazy { UsuariosRemoto() }

    /** Cliente del microservicio Spring Boot silos-service (Retrofit). */
    val monitoreoRemoto: MonitoreoRemoto by lazy { MonitoreoRemoto() }

    /** API externa de clima (Open-Meteo). */
    private val climaApi: ClimaApiService by lazy { RetrofitInstance.clima }

    val siloRepository: SiloRepository by lazy {
        SiloRepository(appContext, baseDatos, api, monitoreoRemoto, preferencias)
    }

    val climaRepository: ClimaRepository by lazy { ClimaRepository(climaApi) }

    /** CRUD de silos en el microservicio (pantalla "Administrar silos"). */
    val adminSilosRepository: AdminSilosRepository by lazy {
        AdminSilosRepository(monitoreoRemoto, preferencias, baseDatos.siloDao(), baseDatos.granjaDao())
    }

    val usuarioRepository: UsuarioRepository by lazy {
        UsuarioRepository(baseDatos.usuarioDao(), preferencias, usuariosRemoto)
    }

    val retroalimentacion: Retroalimentacion by lazy {
        Retroalimentacion(appContext, preferencias)
    }
}
