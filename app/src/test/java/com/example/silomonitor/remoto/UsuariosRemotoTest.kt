package com.example.silomonitor.remoto

import com.example.silomonitor.data.remote.RetrofitInstance
import com.example.silomonitor.data.remote.UsuariosApiService
import com.example.silomonitor.data.remote.UsuariosRemoto
import com.example.silomonitor.data.remote.dto.EstadoUsuariosDto
import com.example.silomonitor.data.remote.dto.LoginRequestDto
import com.example.silomonitor.data.remote.dto.RegistroRequestDto
import com.example.silomonitor.data.remote.dto.UsuarioRemotoDto
import com.example.silomonitor.domain.errores.ServidorRechazoException
import com.example.silomonitor.model.Rol
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.mockk.coEvery
import io.mockk.mockk
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/** Cliente de usuarios-service con la interfaz Retrofit simulada (MockK): no necesita el servidor. */
class UsuariosRemotoTest : FunSpec({

    val url = "http://localhost:8081/"
    val api = mockk<UsuariosApiService>()
    val remoto = UsuariosRemoto(crearServicio = { api })
    val ana = UsuarioRemotoDto("ana@granja.cl", "Ana Rojas", "OPERARIO", 0L)

    fun errorHttp(codigo: Int, mensaje: String) = HttpException(
        Response.error<Any>(codigo, """{"status":$codigo,"mensaje":"$mensaje","errores":{}}""".toResponseBody("application/json".toMediaType()))
    )

    test("login correcto devuelve el usuario") {
        coEvery { api.login(LoginRequestDto("ana@granja.cl", "Clave1234")) } returns ana
        remoto.login(url, "ana@granja.cl", "Clave1234") shouldBe ana
    }

    test("login con credenciales inválidas: 401 con el mensaje del servidor") {
        coEvery { api.login(any()) } throws errorHttp(401, "Correo o contraseña incorrectos")
        val error = shouldThrow<ServidorRechazoException> { remoto.login(url, "ana@granja.cl", "mala") }
        error.codigo shouldBe 401
        error.message shouldBe "Correo o contraseña incorrectos"
    }

    test("registro envía el rol como texto y un correo repetido responde 409") {
        coEvery { api.registrar(RegistroRequestDto("Ana Rojas", "ana@granja.cl", "Clave1234", "OPERARIO")) } returns ana
        remoto.registrar(url, "Ana Rojas", "ana@granja.cl", "Clave1234", Rol.OPERARIO) shouldBe ana

        coEvery { api.registrar(any()) } throws errorHttp(409, "Ya existe una cuenta con ese correo")
        shouldThrow<ServidorRechazoException> {
            remoto.registrar(url, "Ana Rojas", "ana@granja.cl", "Clave1234", Rol.OPERARIO)
        }.codigo shouldBe 409
    }

    test("con el servidor apagado el error indica la dirección") {
        coEvery { api.login(any()) } throws IOException("Connection refused")
        shouldThrow<IOException> { remoto.login(url, "a@b.cl", "x") }.message shouldBe
            "No se pudo conectar con el servidor (http://localhost:8081/)"
    }

    test("probar conexión entrega el estado o el error sin lanzarlo") {
        coEvery { api.estado() } returns EstadoUsuariosDto("usuarios-service", "1.0.0", "OK", 3)
        remoto.probarConexion(url).getOrThrow().usuarios shouldBe 3
        coEvery { api.estado() } throws IOException("refused")
        remoto.probarConexion(url).isFailure shouldBe true
    }

    test("RetrofitInstance crea y reutiliza el cliente de usuarios por dirección") {
        RetrofitInstance.usuarios(url) shouldBeSameInstanceAs RetrofitInstance.usuarios(url)
    }
})
