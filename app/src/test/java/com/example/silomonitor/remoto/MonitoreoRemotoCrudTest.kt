package com.example.silomonitor.remoto

import com.example.silomonitor.data.remote.ClimaApiService
import com.example.silomonitor.data.remote.MonitoreoRemoto
import com.example.silomonitor.data.remote.RetrofitInstance
import com.example.silomonitor.domain.errores.ServidorRechazoException
import com.example.silomonitor.data.remote.SiloApiSimulada
import com.example.silomonitor.data.remote.SilosApiService
import com.example.silomonitor.data.remote.dto.GranjaRemotaDto
import com.example.silomonitor.data.remote.dto.SiloCrearDto
import com.example.silomonitor.data.remote.dto.SiloEditarDto
import com.example.silomonitor.data.remote.dto.SiloRemotoDto
import com.example.silomonitor.data.local.entity.SiloEntity
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/** CRUD de silos en el cliente Retrofit, la creación de los clientes y la API simulada (modo demo). */
class MonitoreoRemotoCrudTest : FunSpec({

    val url = "http://localhost:8080/"
    val api = mockk<SilosApiService>()
    val remoto = MonitoreoRemoto(crearServicio = { api })
    val silo = SiloRemotoDto("P-09", 1, "Granja El Peumo", "Silo P-09", "Inicio", 10_000.0, 1_000.0, 400.0, 10.0, "CRITICO", 0L)

    test("GET, POST y PUT devuelven lo que responde el microservicio") {
        coEvery { api.obtenerGranjas() } returns listOf(GranjaRemotaDto(1, "Granja El Peumo", "Melipilla"))
        coEvery { api.obtenerSilos() } returns listOf(silo)
        coEvery { api.crearSilo(any()) } returns silo
        coEvery { api.actualizarSilo("P-09", any()) } returns silo

        remoto.listarGranjas(url).single().id shouldBe 1
        remoto.listarSilos(url).single().id shouldBe "P-09"
        remoto.crearSilo(url, SiloCrearDto("P-09", 1, "Silo P-09", "Inicio", 10_000.0, 1_000.0, 400.0)) shouldBe silo
        remoto.actualizarSilo(url, "P-09", SiloEditarDto("Silo P-09", "Inicio", 10_000.0, 400.0)) shouldBe silo
    }

    test("DELETE: 204 es éxito y 404 se informa con el mensaje del servidor") {
        coEvery { api.eliminarSilo("P-09") } returns Response.success(204, Unit)
        remoto.eliminarSilo(url, "P-09")

        coEvery { api.eliminarSilo("X-99") } returns Response.error(
            404, """{"status":404,"mensaje":"No existe el silo X-99","errores":{}}""".toResponseBody("application/json".toMediaType())
        )
        val error = shouldThrow<ServidorRechazoException> { remoto.eliminarSilo(url, "X-99") }
        error.message shouldBe "No existe el silo X-99"
        error.codigo shouldBe 404
    }

    test("un error sin cuerpo JSON usa un mensaje genérico") {
        coEvery { api.obtenerGranjas() } throws HttpException(Response.error<Any>(500, "".toResponseBody(null)))
        shouldThrow<ServidorRechazoException> { remoto.listarGranjas(url) }.message shouldBe "El servidor respondió con error 500"
    }

    test("probar conexión fallida devuelve el error en vez de lanzarlo") {
        coEvery { api.estado() } throws IOException("refused")
        remoto.probarConexion(url).isFailure shouldBe true
    }

    test("RetrofitInstance crea un cliente por dirección y lo reutiliza") {
        val a = RetrofitInstance.silos("http://localhost:8080/")
        a shouldBeSameInstanceAs RetrofitInstance.silos("http://localhost:8080/")
        RetrofitInstance.clima.shouldBeInstanceOfClima()
        ClimaApiService.URL_BASE shouldBe "https://api.open-meteo.com/"
    }

    test("la API simulada descuenta consumo y puede simular falta de conexión") {
        runTest {
            val simulada = SiloApiSimulada()
            val silos = listOf(SiloEntity("P-01", 1, "Silo P-01", "Inicio", 10_000.0, 5_000.0, 500.0, 0L))
            val lecturas = simulada.obtenerLecturas(silos, sinConexion = false)
            (lecturas.single().nivelKg < 5_000.0) shouldBe true
            shouldThrow<IOException> { simulada.obtenerLecturas(silos, sinConexion = true) }
        }
    }
})

private fun ClimaApiService.shouldBeInstanceOfClima() = (this is ClimaApiService) shouldBe true
