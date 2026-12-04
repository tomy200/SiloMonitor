package com.example.silomonitor.servidor

import com.example.silomonitor.data.preferences.PreferenciasDataStore
import com.example.silomonitor.data.remote.MonitoreoRemoto
import com.example.silomonitor.data.remote.dto.EstadoServicioDto
import com.example.silomonitor.viewmodel.ServidorViewModel
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldNotBeNull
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

/** Configuración del servidor: validación de la URL y "Probar conexión", con dependencias simuladas. */
@OptIn(ExperimentalCoroutinesApi::class)
class ServidorViewModelTest : FunSpec({

    beforeTest { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterTest { Dispatchers.resetMain() }

    fun preferencias(): PreferenciasDataStore = mockk {
        every { usarServidor } returns flowOf(true)
        every { urlServidor } returns flowOf("http://localhost:8080/")
        coEvery { guardarUrlServidor(any()) } just runs
    }

    test("carga la dirección guardada en DataStore") {
        val viewModel = ServidorViewModel(preferencias(), mockk())

        viewModel.estado.value.urlEditada shouldBe "http://localhost:8080/"
        viewModel.estado.value.usarServidor shouldBe true
    }

    test("una dirección inválida no se guarda y muestra el error") {
        val prefs = preferencias()
        val viewModel = ServidorViewModel(prefs, mockk())

        viewModel.onUrlChange("servidor-sin-protocolo")
        val guardado = viewModel.guardarUrl()

        guardado shouldBe false
        viewModel.estado.value.errorUrl shouldBe "Formato inválido. Ejemplo: http://localhost:8080/"
        coVerify(exactly = 0) { prefs.guardarUrlServidor(any()) }
    }

    test("una dirección válida se guarda con la barra final") {
        val prefs = preferencias()
        val viewModel = ServidorViewModel(prefs, mockk())

        viewModel.onUrlChange("http://10.0.2.2:8080")
        viewModel.guardarUrl() shouldBe true

        coVerify { prefs.guardarUrlServidor("http://10.0.2.2:8080/") }
    }

    test("probar conexión exitosa muestra el servicio conectado") {
        val remoto = mockk<MonitoreoRemoto>()
        coEvery { remoto.probarConexion("http://localhost:8080/") } returns
            Result.success(EstadoServicioDto("silos-service", "1.0.0", "OK", 0L, 12))
        val viewModel = ServidorViewModel(preferencias(), remoto)

        viewModel.probarConexion()

        viewModel.estado.value.conexionOk shouldBe true
        viewModel.estado.value.mensajePrueba shouldBe "Conectado a silos-service 1.0.0 · 12 silos"
    }

    test("probar conexión fallida muestra el motivo") {
        val remoto = mockk<MonitoreoRemoto>()
        coEvery { remoto.probarConexion(any()) } returns
            Result.failure(IOException("No se pudo conectar con el servidor (http://localhost:8080/)"))
        val viewModel = ServidorViewModel(preferencias(), remoto)

        viewModel.probarConexion()

        viewModel.estado.value.conexionOk shouldBe false
        viewModel.estado.value.mensajePrueba.shouldNotBeNull()
        viewModel.estado.value.probando shouldBe false
    }
})
