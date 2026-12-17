package com.example.silomonitor.servidor

import com.example.silomonitor.data.preferences.PreferenciasDataStore
import com.example.silomonitor.data.remote.MonitoreoRemoto
import com.example.silomonitor.data.remote.UsuariosRemoto
import com.example.silomonitor.data.remote.dto.EstadoServicioDto
import com.example.silomonitor.data.remote.dto.EstadoUsuariosDto
import com.example.silomonitor.viewmodel.ServidorViewModel
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import java.io.IOException

/** Configuración de los dos microservicios: validación de las URL y "Probar conexión", con dependencias simuladas. */
@OptIn(ExperimentalCoroutinesApi::class)
class ServidorViewModelTest : FunSpec({

    beforeTest { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterTest { Dispatchers.resetMain() }

    fun preferencias(): PreferenciasDataStore = mockk {
        every { usarServidor } returns flowOf(true)
        every { urlServidor } returns flowOf("http://localhost:8080/")
        every { urlUsuarios } returns flowOf("http://localhost:8081/")
        coEvery { guardarUrlServidor(any()) } just runs
        coEvery { guardarUrlUsuarios(any()) } just runs
        coEvery { guardarUsarServidor(any()) } just runs
    }

    test("carga las dos direcciones guardadas en DataStore") {
        val viewModel = ServidorViewModel(preferencias(), mockk(), mockk())

        viewModel.estado.value.urlEditada shouldBe "http://localhost:8080/"
        viewModel.estado.value.urlUsuariosEditada shouldBe "http://localhost:8081/"
        viewModel.estado.value.usarServidor shouldBe true
        viewModel.estado.value.hayCambios shouldBe false
    }

    test("una dirección inválida no se guarda y muestra el error en su campo") {
        val prefs = preferencias()
        val viewModel = ServidorViewModel(prefs, mockk(), mockk())

        viewModel.onUrlChange("servidor-sin-protocolo")
        viewModel.onUrlUsuariosChange("http://192.168.1.5:8081/")
        val guardado = viewModel.guardarUrl()

        guardado shouldBe false
        viewModel.estado.value.errorUrl shouldBe "Formato inválido. Ejemplo: http://localhost:8080/"
        viewModel.estado.value.errorUrlUsuarios!!.startsWith("Por seguridad") shouldBe true
        coVerify(exactly = 0) { prefs.guardarUrlServidor(any()) }
    }

    test("direcciones válidas se guardan con la barra final") {
        val prefs = preferencias()
        val viewModel = ServidorViewModel(prefs, mockk(), mockk())

        viewModel.onUrlChange("http://10.0.2.2:8080")
        viewModel.onUrlUsuariosChange("http://10.0.2.2:8081")
        viewModel.estado.value.hayCambios shouldBe true
        viewModel.guardarUrl() shouldBe true

        coVerify { prefs.guardarUrlServidor("http://10.0.2.2:8080/") }
        coVerify { prefs.guardarUrlUsuarios("http://10.0.2.2:8081/") }
    }

    test("activar o desactivar los microservicios se guarda en DataStore") {
        val prefs = preferencias()
        ServidorViewModel(prefs, mockk(), mockk()).cambiarUsarServidor(false)
        coVerify { prefs.guardarUsarServidor(false) }
    }

    test("probar conexión consulta los dos servicios y muestra cada resultado") {
        val remoto = mockk<MonitoreoRemoto>()
        val usuarios = mockk<UsuariosRemoto>()
        coEvery { remoto.probarConexion("http://localhost:8080/") } returns
            Result.success(EstadoServicioDto("silos-service", "1.0.0", "OK", 0L, 12))
        coEvery { usuarios.probarConexion("http://localhost:8081/") } returns
            Result.failure(IOException("No se pudo conectar con el servidor (http://localhost:8081/)"))
        val viewModel = ServidorViewModel(preferencias(), remoto, usuarios)

        viewModel.probarConexion()

        val estado = viewModel.estado.value
        estado.conexionOk shouldBe true
        estado.mensajePrueba shouldBe "Conectado a silos-service 1.0.0 · 12 silos"
        estado.conexionUsuariosOk shouldBe false
        estado.mensajePruebaUsuarios shouldBe "No se pudo conectar con el servidor (http://localhost:8081/)"
        estado.probando shouldBe false
    }

    test("con los dos servicios arriba muestra el total de usuarios") {
        val remoto = mockk<MonitoreoRemoto>()
        val usuarios = mockk<UsuariosRemoto>()
        coEvery { remoto.probarConexion(any()) } returns Result.failure(IOException())
        coEvery { usuarios.probarConexion(any()) } returns
            Result.success(EstadoUsuariosDto("usuarios-service", "1.0.0", "OK", 3))
        val viewModel = ServidorViewModel(preferencias(), remoto, usuarios)

        viewModel.probarConexion()

        viewModel.estado.value.mensajePrueba shouldBe "No se pudo conectar con silos-service"
        viewModel.estado.value.mensajePruebaUsuarios shouldBe "Conectado a usuarios-service 1.0.0 · 3 usuarios"
    }

    test("al escribir se borra el resultado anterior de la prueba") {
        val viewModel = ServidorViewModel(preferencias(), mockk(), mockk())
        viewModel.onUrlUsuariosChange("http://localhost:9090/")
        viewModel.estado.value.mensajePruebaUsuarios.shouldBeNull()
        viewModel.estado.value.urlUsuariosEditada shouldBe "http://localhost:9090/"
    }
})
