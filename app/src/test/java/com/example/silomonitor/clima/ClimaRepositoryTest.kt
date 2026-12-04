package com.example.silomonitor.clima

import com.example.silomonitor.data.remote.ClimaApiService
import com.example.silomonitor.data.remote.dto.ClimaActualDto
import com.example.silomonitor.data.remote.dto.ClimaRespuestaDto
import com.example.silomonitor.repository.ClimaRepository
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException

/** Repositorio de clima con la API externa simulada por MockK (no se usa internet). */
class ClimaRepositoryTest : FunSpec({

    val api = mockk<ClimaApiService>()
    val repositorio = ClimaRepository(api)

    fun respuesta(temp: Double, humedad: Int, lluvia: Double = 0.0, codigo: Int = 3) = ClimaRespuestaDto(
        latitude = -33.69,
        longitude = -71.21,
        current = ClimaActualDto("2026-12-04T14:00", temp, humedad, lluvia, codigo, 12.0)
    )

    test("convierte la respuesta de la API al modelo de la app") {
        coEvery { api.obtenerClimaActual(any(), any(), any(), any()) } returns respuesta(22.5, 50)

        val clima = repositorio.obtenerClima(granjaId = 1).getOrThrow()

        clima.temperaturaC shouldBe 22.5
        clima.humedadPct shouldBe 50
        clima.descripcion shouldBe "Nublado"
        clima.hora shouldBe "14:00"
        clima.recomendacion.shouldBeNull()
    }

    test("usa las coordenadas de la granja (Melipilla)") {
        coEvery { api.obtenerClimaActual(any(), any(), any(), any()) } returns respuesta(20.0, 40)

        repositorio.obtenerClima(granjaId = 1)

        coVerify { api.obtenerClimaActual(-33.6891, -71.2153, any(), any()) }
    }

    test("con humedad alta recomienda revisar el silo") {
        coEvery { api.obtenerClimaActual(any(), any(), any(), any()) } returns respuesta(15.0, 90)

        val clima = repositorio.obtenerClima(granjaId = 2).getOrThrow()

        clima.recomendacion!! shouldContain "Humedad alta"
    }

    test("sin internet devuelve un error claro en vez de cerrar la app") {
        coEvery { api.obtenerClimaActual(any(), any(), any(), any()) } throws IOException("timeout")

        val resultado = repositorio.obtenerClima(granjaId = 1)

        resultado.isFailure.shouldBeTrue()
        resultado.exceptionOrNull()!!.message shouldBe "Sin internet: no se pudo consultar el clima"
    }

    test("una granja sin ubicación no llama a la API") {
        val apiNueva = mockk<ClimaApiService>()

        val resultado = ClimaRepository(apiNueva).obtenerClima(granjaId = 99)

        resultado.isFailure.shouldBeTrue()
        coVerify(exactly = 0) { apiNueva.obtenerClimaActual(any(), any(), any(), any()) }
    }
})
