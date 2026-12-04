package com.example.silomonitor.clima

import com.example.silomonitor.model.ClimaGranja
import com.example.silomonitor.model.ClimaUiState
import com.example.silomonitor.repository.ClimaRepository
import com.example.silomonitor.viewmodel.ClimaViewModel
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import java.io.IOException

/** ViewModel de clima con el repositorio simulado (MockK) y corrutinas de prueba. */
@OptIn(ExperimentalCoroutinesApi::class)
class ClimaViewModelTest : FunSpec({

    // viewModelScope usa Dispatchers.Main: en las pruebas se reemplaza por un despachador de prueba
    beforeTest { Dispatchers.setMain(UnconfinedTestDispatcher()) }
    afterTest { Dispatchers.resetMain() }

    val clima = ClimaGranja(1, 21.0, 60, 0.0, 10.0, "Despejado", null, "12:00")

    test("al iniciar muestra el estado Cargando") {
        val viewModel = ClimaViewModel(mockk())
        viewModel.estado.value shouldBe ClimaUiState.Cargando
    }

    test("si el repositorio responde, el estado pasa a Exito con el clima") {
        val repositorio = mockk<ClimaRepository>()
        coEvery { repositorio.obtenerClima(1) } returns Result.success(clima)
        val viewModel = ClimaViewModel(repositorio)

        viewModel.cargar(1)

        viewModel.estado.value shouldBe ClimaUiState.Exito(clima)
    }

    test("si el repositorio falla, el estado pasa a Error con el mensaje") {
        val repositorio = mockk<ClimaRepository>()
        coEvery { repositorio.obtenerClima(1) } returns Result.failure(IOException("Sin internet"))
        val viewModel = ClimaViewModel(repositorio)

        viewModel.cargar(1)

        val estado = viewModel.estado.value
        estado.shouldBeInstanceOf<ClimaUiState.Error>()
        estado.mensaje shouldBe "Sin internet"
    }

    test("no vuelve a pedir el clima de la misma granja si ya lo tiene") {
        val repositorio = mockk<ClimaRepository>()
        coEvery { repositorio.obtenerClima(1) } returns Result.success(clima)
        val viewModel = ClimaViewModel(repositorio)

        viewModel.cargar(1)
        viewModel.cargar(1)

        coVerify(exactly = 1) { repositorio.obtenerClima(1) }
    }

    test("reintentar vuelve a consultar después de un error") {
        val repositorio = mockk<ClimaRepository>()
        coEvery { repositorio.obtenerClima(2) } returnsMany listOf(
            Result.failure(IOException("Sin internet")),
            Result.success(clima.copy(granjaId = 2))
        )
        val viewModel = ClimaViewModel(repositorio)

        viewModel.cargar(2)
        viewModel.reintentar()

        viewModel.estado.value.shouldBeInstanceOf<ClimaUiState.Exito>()
        coVerify(exactly = 2) { repositorio.obtenerClima(2) }
    }
})
