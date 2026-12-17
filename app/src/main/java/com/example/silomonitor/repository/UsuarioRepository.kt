package com.example.silomonitor.repository

import com.example.silomonitor.data.local.dao.UsuarioDao
import com.example.silomonitor.data.local.entity.UsuarioEntity
import com.example.silomonitor.data.preferences.PreferenciasDataStore
import com.example.silomonitor.data.remote.UsuariosRemoto
import com.example.silomonitor.data.remote.dto.UsuarioRemotoDto
import com.example.silomonitor.domain.errores.ServidorRechazoException
import com.example.silomonitor.model.ResultadoLogin
import com.example.silomonitor.model.Rol
import com.example.silomonitor.model.Sesion
import com.example.silomonitor.util.Seguridad
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.io.IOException

/**
 * Autenticación y registro de usuarios, y manejo de la sesión.
 *
 * Con el microservicio activado (Perfil → Servidor), el login y el registro se hacen contra
 * usuarios-service, y el usuario se copia en Room para poder entrar después sin conexión.
 * Si el servidor no responde, el login usa la copia local; el registro, en cambio, exige el servidor
 * para que no existan cuentas que el servidor no conoce.
 */
class UsuarioRepository(
    private val usuarioDao: UsuarioDao,
    private val preferencias: PreferenciasDataStore,
    private val remoto: UsuariosRemoto
) {

    val sesion: Flow<Sesion?> = preferencias.sesion

    fun observarUsuario(correo: String): Flow<UsuarioEntity?> = usuarioDao.observar(correo)

    /** true si hay que usar usuarios-service (microservicio activo y sin la simulación "sin conexión"). */
    private suspend fun usarServidor(): Boolean =
        preferencias.usarServidor.first() && !preferencias.simularSinConexion.first()

    suspend fun autenticar(correo: String, clave: String, recordar: Boolean): ResultadoLogin {
        val correoNormalizado = correo.trim().lowercase()
        if (usarServidor()) {
            try {
                val usuario = remoto.login(preferencias.urlUsuarios.first(), correoNormalizado, clave)
                guardarCopiaLocal(usuario, clave)
                return iniciarSesion(usuario.correo, usuario.nombre, Rol.desde(usuario.rol), recordar)
            } catch (e: CancellationException) {
                throw e
            } catch (e: ServidorRechazoException) {
                // 401: el servidor dice que las credenciales no son válidas
                return ResultadoLogin.Error(e.message ?: "Correo o contraseña incorrectos")
            } catch (e: IOException) {
                // Sin conexión con usuarios-service: se intenta con la copia guardada en el teléfono
            }
        }
        return autenticarLocal(correoNormalizado, clave, recordar)
    }

    /** Verificación contra la tabla local (modo sin servidor). El mensaje es genérico para no revelar qué correos existen. */
    private suspend fun autenticarLocal(correo: String, clave: String, recordar: Boolean): ResultadoLogin {
        delay(1_200) // simula la verificación (Guía 5: suspend + delay)
        val usuario = usuarioDao.buscarPorCorreo(correo)
        if (usuario == null || usuario.claveHash != Seguridad.sha256(clave)) {
            return ResultadoLogin.Error("Correo o contraseña incorrectos")
        }
        return iniciarSesion(usuario.correo, usuario.nombre, Rol.desde(usuario.rol), recordar)
    }

    /**
     * Crea una cuenta nueva con el cargo elegido y deja la sesión iniciada.
     * El correo se guarda en minúsculas para que el login no distinga mayúsculas.
     */
    suspend fun registrar(nombre: String, correo: String, clave: String, rol: Rol): ResultadoLogin {
        val correoNormalizado = correo.trim().lowercase()
        val nombreLimpio = nombre.trim().replace(Regex("\\s+"), " ")
        if (usarServidor()) {
            return try {
                val usuario = remoto.registrar(preferencias.urlUsuarios.first(), nombreLimpio, correoNormalizado, clave, rol)
                guardarCopiaLocal(usuario, clave)
                iniciarSesion(usuario.correo, usuario.nombre, rol, recordar = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: ServidorRechazoException) {
                ResultadoLogin.Error(e.message ?: "No se pudo crear la cuenta")
            } catch (e: IOException) {
                ResultadoLogin.Error("No se pudo conectar con usuarios-service. Revisa que esté encendido e intenta de nuevo.")
            }
        }
        delay(1_000) // simula la llamada al servidor
        if (usuarioDao.buscarPorCorreo(correoNormalizado) != null) {
            return ResultadoLogin.Error("Ya existe una cuenta con ese correo")
        }
        usuarioDao.insertarNuevo(
            UsuarioEntity(
                correo = correoNormalizado,
                nombre = nombreLimpio,
                rol = rol.name,
                claveHash = Seguridad.sha256(clave)
            )
        )
        return iniciarSesion(correoNormalizado, nombreLimpio, rol, recordar = true)
    }

    /** Copia en Room al usuario que validó el servidor (conserva su foto de perfil si ya la tenía). */
    private suspend fun guardarCopiaLocal(usuario: UsuarioRemotoDto, clave: String) {
        val existente = usuarioDao.buscarPorCorreo(usuario.correo)
        usuarioDao.insertarTodos(
            listOf(
                UsuarioEntity(
                    correo = usuario.correo,
                    nombre = usuario.nombre,
                    rol = usuario.rol,
                    claveHash = Seguridad.sha256(clave),
                    fotoUri = existente?.fotoUri
                )
            )
        )
    }

    private suspend fun iniciarSesion(correo: String, nombre: String, rol: Rol, recordar: Boolean): ResultadoLogin {
        val sesion = Sesion(correo = correo, nombre = nombre, rol = rol, recordar = recordar)
        preferencias.guardarSesion(sesion)
        return ResultadoLogin.Exito(sesion)
    }

    suspend fun actualizarFoto(correo: String, fotoUri: String?) {
        usuarioDao.actualizarFoto(correo, fotoUri)
    }

    suspend fun cerrarSesion() {
        preferencias.cerrarSesion()
    }
}
