package com.example.silomonitor.repositorio

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.silomonitor.data.local.SiloDatabase
import com.example.silomonitor.data.preferences.PreferenciasDataStore
import com.example.silomonitor.data.remote.UsuariosRemoto
import com.example.silomonitor.data.remote.dto.UsuarioRemotoDto
import com.example.silomonitor.data.seed.DatosSimulados
import com.example.silomonitor.domain.errores.ServidorRechazoException
import com.example.silomonitor.model.ResultadoLogin
import com.example.silomonitor.model.Rol
import com.example.silomonitor.repository.UsuarioRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Login y registro con la tabla de usuarios real (Room en memoria), DataStore simulado
 * y el microservicio usuarios-service simulado con MockK.
 */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class, sdk = [34])
class UsuarioRepositoryTest {

    private lateinit var db: SiloDatabase
    private val usarServidor = MutableStateFlow(false)
    private val url = "http://localhost:8081/"
    private val remoto = mockk<UsuariosRemoto>()
    private val preferencias = mockk<PreferenciasDataStore>(relaxed = true) {
        every { usarServidor } returns this@UsuarioRepositoryTest.usarServidor
        every { simularSinConexion } returns MutableStateFlow(false)
        every { urlUsuarios } returns MutableStateFlow(url)
    }
    private lateinit var repositorio: UsuarioRepository

    @Before
    fun preparar() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, SiloDatabase::class.java).allowMainThreadQueries().build()
        runBlocking { db.usuarioDao().insertarTodos(DatosSimulados.generar().usuarios) }
        repositorio = UsuarioRepository(db.usuarioDao(), preferencias, remoto)
    }

    @After
    fun cerrar() = db.close()

    @Test
    fun ingresaConUnUsuarioDeDemostracionYGuardaLaSesion() = runBlocking {
        val resultado = repositorio.autenticar(" SUPERVISOR@silomonitor.test ", "Super1234", recordar = true)

        assertTrue(resultado is ResultadoLogin.Exito)
        assertEquals(Rol.SUPERVISOR, (resultado as ResultadoLogin.Exito).sesion.rol)
        coVerify { preferencias.guardarSesion(resultado.sesion) }
    }

    @Test
    fun rechazaUnaClaveIncorrectaConUnMensajeGenerico() = runBlocking {
        val resultado = repositorio.autenticar("supervisor@silomonitor.test", "otraClave1", recordar = false)
        assertEquals(ResultadoLogin.Error("Correo o contraseña incorrectos"), resultado)
        assertEquals(ResultadoLogin.Error("Correo o contraseña incorrectos"),
            repositorio.autenticar("nadie@silomonitor.test", "Clave1234", recordar = false))
    }

    @Test
    fun registraUnaCuentaNuevaYNoPermiteCorreosRepetidos() = runBlocking {
        val nuevo = repositorio.registrar("  Ana   Rojas ", "Ana@Granja.cl", "Clave1234", Rol.OPERARIO)
        assertTrue(nuevo is ResultadoLogin.Exito)
        assertEquals("Ana Rojas", (nuevo as ResultadoLogin.Exito).sesion.nombre)
        assertEquals("ana@granja.cl", nuevo.sesion.correo)

        val repetido = repositorio.registrar("Ana Rojas", "ana@granja.cl", "Clave1234", Rol.OPERARIO)
        assertEquals(ResultadoLogin.Error("Ya existe una cuenta con ese correo"), repetido)

        val login = repositorio.autenticar("ana@granja.cl", "Clave1234", recordar = true)
        assertTrue(login is ResultadoLogin.Exito)
    }

    @Test
    fun guardaLaFotoDePerfilYCierraLaSesion() = runBlocking {
        repositorio.actualizarFoto("operario@silomonitor.test", "content://foto")
        assertEquals("content://foto", repositorio.observarUsuario("operario@silomonitor.test").first()?.fotoUri)

        repositorio.cerrarSesion()
        coVerify { preferencias.cerrarSesion() }
    }

    // ---------------------------- Con el microservicio usuarios-service ----------------------------

    @Test
    fun conElServidorElLoginLoValidaUsuariosServiceYGuardaUnaCopiaLocal() = runBlocking {
        usarServidor.value = true
        coEvery { remoto.login(url, "ana@granja.cl", "Clave1234") } returns
            UsuarioRemotoDto("ana@granja.cl", "Ana Rojas", "SUPERVISOR", 0L)

        val resultado = repositorio.autenticar("ANA@granja.cl", "Clave1234", recordar = true)

        assertEquals(Rol.SUPERVISOR, (resultado as ResultadoLogin.Exito).sesion.rol)
        // La copia local permite entrar después sin conexión
        usarServidor.value = false
        assertTrue(repositorio.autenticar("ana@granja.cl", "Clave1234", recordar = true) is ResultadoLogin.Exito)
    }

    @Test
    fun siElServidorRechazaLasCredencialesNoSeUsaLaCopiaLocal() = runBlocking {
        usarServidor.value = true
        coEvery { remoto.login(any(), any(), any()) } throws ServidorRechazoException("Correo o contraseña incorrectos", 401)

        val resultado = repositorio.autenticar("supervisor@silomonitor.test", "Super1234", recordar = true)

        assertEquals(ResultadoLogin.Error("Correo o contraseña incorrectos"), resultado)
    }

    @Test
    fun conElServidorApagadoElLoginUsaLaCopiaLocal() = runBlocking {
        usarServidor.value = true
        coEvery { remoto.login(any(), any(), any()) } throws java.io.IOException("sin red")

        val resultado = repositorio.autenticar("supervisor@silomonitor.test", "Super1234", recordar = true)

        assertTrue(resultado is ResultadoLogin.Exito)
    }

    @Test
    fun elRegistroConServidorUsaUsuariosServiceYMuestraSusErrores() = runBlocking {
        usarServidor.value = true
        coEvery { remoto.registrar(url, "Ana Rojas", "ana@granja.cl", "Clave1234", Rol.OPERARIO) } returns
            UsuarioRemotoDto("ana@granja.cl", "Ana Rojas", "OPERARIO", 0L)
        assertTrue(repositorio.registrar(" Ana  Rojas", "ana@granja.cl", "Clave1234", Rol.OPERARIO) is ResultadoLogin.Exito)

        coEvery { remoto.registrar(any(), any(), any(), any(), any()) } throws
            ServidorRechazoException("Ya existe una cuenta con ese correo", 409)
        assertEquals(ResultadoLogin.Error("Ya existe una cuenta con ese correo"),
            repositorio.registrar("Ana Rojas", "ana@granja.cl", "Clave1234", Rol.OPERARIO))

        coEvery { remoto.registrar(any(), any(), any(), any(), any()) } throws java.io.IOException("sin red")
        val sinConexion = repositorio.registrar("Luis Soto", "luis@granja.cl", "Clave1234", Rol.OPERARIO)
        assertTrue((sinConexion as ResultadoLogin.Error).mensaje.startsWith("No se pudo conectar con usuarios-service"))
    }
}
