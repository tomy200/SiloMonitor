package com.example.silomonitor.data.remote

import com.example.silomonitor.data.remote.dto.EstadoUsuariosDto
import com.example.silomonitor.data.remote.dto.LoginRequestDto
import com.example.silomonitor.data.remote.dto.RegistroRequestDto
import com.example.silomonitor.data.remote.dto.UsuarioRemotoDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/** Endpoints del microservicio usuarios-service que usa la app (Retrofit genera la implementación). */
interface UsuariosApiService {

    @GET("api/estado")
    suspend fun estado(): EstadoUsuariosDto

    @POST("api/usuarios/login")
    suspend fun login(@Body credenciales: LoginRequestDto): UsuarioRemotoDto

    @POST("api/usuarios/registro")
    suspend fun registrar(@Body datos: RegistroRequestDto): UsuarioRemotoDto
}
