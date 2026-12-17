package com.example.silomonitor.data.remote

import com.example.silomonitor.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Crea los clientes Retrofit de la app.
 * - Clima: URL fija de Open-Meteo.
 * - Microservicios (silos-service y usuarios-service): la URL la elige el usuario en Perfil,
 *   por eso se crea (y se guarda) un cliente por URL.
 */
object RetrofitInstance {

    private val cliente: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .addInterceptor(
                // En debug se ven las peticiones en Logcat (filtro "okhttp"); en release no se registra nada
                HttpLoggingInterceptor().apply {
                    level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
                }
            )
            .build()
    }

    private fun crear(urlBase: String): Retrofit = Retrofit.Builder()
        .baseUrl(urlBase)
        .client(cliente)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val clima: ClimaApiService by lazy { crear(ClimaApiService.URL_BASE).create(ClimaApiService::class.java) }

    private val serviciosSilos = mutableMapOf<String, SilosApiService>()

    @Synchronized
    fun silos(urlBase: String): SilosApiService =
        serviciosSilos.getOrPut(urlBase) { crear(urlBase).create(SilosApiService::class.java) }

    private val serviciosUsuarios = mutableMapOf<String, UsuariosApiService>()

    @Synchronized
    fun usuarios(urlBase: String): UsuariosApiService =
        serviciosUsuarios.getOrPut(urlBase) { crear(urlBase).create(UsuariosApiService::class.java) }
}
