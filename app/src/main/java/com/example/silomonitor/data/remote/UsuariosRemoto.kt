package com.example.silomonitor.data.remote

import com.example.silomonitor.data.remote.dto.EstadoUsuariosDto
import com.example.silomonitor.data.remote.dto.LoginRequestDto
import com.example.silomonitor.data.remote.dto.RegistroRequestDto
import com.example.silomonitor.data.remote.dto.UsuarioRemotoDto
import com.example.silomonitor.model.Rol
import kotlinx.coroutines.CancellationException

/**
 * Cliente del microservicio usuarios-service (login y registro).
 * @param crearServicio recibe la URL base y entrega la interfaz Retrofit; en las pruebas se reemplaza con MockK.
 */
class UsuariosRemoto(
    private val crearServicio: (String) -> UsuariosApiService = RetrofitInstance::usuarios
) {

    suspend fun probarConexion(urlBase: String): Result<EstadoUsuariosDto> =
        runCatching { llamar(urlBase) { estado() } }.onFailure { if (it is CancellationException) throw it }

    /** POST /api/usuarios/login. Un 401 llega como ServidorRechazoException con "Correo o contraseña incorrectos". */
    suspend fun login(urlBase: String, correo: String, clave: String): UsuarioRemotoDto =
        llamar(urlBase) { login(LoginRequestDto(correo, clave)) }

    /** POST /api/usuarios/registro. Un 409 llega como ServidorRechazoException con "Ya existe una cuenta con ese correo". */
    suspend fun registrar(urlBase: String, nombre: String, correo: String, clave: String, rol: Rol): UsuarioRemotoDto =
        llamar(urlBase) { registrar(RegistroRequestDto(nombre, correo, clave, rol.name)) }

    private suspend fun <T> llamar(urlBase: String, bloque: suspend UsuariosApiService.() -> T): T =
        ErroresRemotos.llamar(urlBase) { crearServicio(urlBase).bloque() }
}
