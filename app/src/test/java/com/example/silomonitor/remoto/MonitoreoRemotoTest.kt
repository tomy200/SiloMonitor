package com.example.silomonitor.remoto

import com.example.silomonitor.data.remote.MonitoreoRemoto
import com.example.silomonitor.domain.errores.ServidorRechazoException
import com.example.silomonitor.data.remote.SilosApiService
import com.example.silomonitor.data.remote.dto.EstadoServicioDto
import com.example.silomonitor.data.remote.dto.SiloRemotoDto
import com.example.silomonitor.model.TipoMovimiento
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.mockk
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException

/** Cliente del microservicio con la interfaz Retrofit simulada (MockK): no necesita el servidor. */
class MonitoreoRemotoTest : FunSpec({

    val url = "http://localhost:8080/"
    val api = mockk<SilosApiService>()
    val remoto = MonitoreoRemoto(crearServicio = { api })

    fun silo(id: String, nivel: Double) = SiloRemotoDto(
        id, 1, "Granja El Peumo", "Silo $id", "Inicio", 10_000.0, nivel, 500.0, nivel / 100, "NORMAL", 1_000L
    )

    fun errorHttp(codigo: Int, json: String) =
        HttpException(Response.error<Any>(codigo, json.toResponseBody("application/json".toMediaType())))

    test("GET /api/silos se convierte en lecturas de nivel") {
        coEvery { api.obtenerSilos() } returns listOf(silo("P-01", 7_000.0), silo("P-02", 1_500.0))

        val lecturas = remoto.obtenerLecturas(url)

        lecturas shouldHaveSize 2
        lecturas[1].siloId shouldBe "P-02"
        lecturas[1].nivelKg shouldBe 1_500.0
        lecturas[1].fechaLectura shouldBe 1_000L
    }

    test("si el servidor rechaza el movimiento, se usa el mensaje que envía Spring Boot") {
        coEvery { api.registrarMovimiento(any(), any()) } throws errorHttp(
            422, """{"status":422,"mensaje":"La carga supera la capacidad libre del silo (máx. 300 kg)","errores":{}}"""
        )

        val error = shouldThrow<ServidorRechazoException> {
            remoto.enviarMovimiento(url, "P-01", TipoMovimiento.CARGA, 5_000.0, "", "Juan Pérez")
        }

        error.codigo shouldBe 422
        error.message shouldBe "La carga supera la capacidad libre del silo (máx. 300 kg)"
    }

    test("en un error 400 se muestra el error del campo") {
        coEvery { api.registrarMovimiento(any(), any()) } throws errorHttp(
            400, """{"status":400,"mensaje":"Los datos enviados no son válidos","errores":{"cantidadKg":"La cantidad debe ser mayor a 0"}}"""
        )

        val error = shouldThrow<ServidorRechazoException> {
            remoto.enviarMovimiento(url, "P-01", TipoMovimiento.CARGA, -1.0, "", "Juan Pérez")
        }

        error.message shouldBe "La cantidad debe ser mayor a 0"
    }

    test("si el servidor está apagado, el error indica la dirección") {
        coEvery { api.obtenerSilos() } throws IOException("Connection refused")

        val error = shouldThrow<IOException> { remoto.obtenerLecturas(url) }

        error.message shouldBe "No se pudo conectar con el servidor (http://localhost:8080/)"
    }

    test("probar conexión entrega el estado del servicio") {
        coEvery { api.estado() } returns EstadoServicioDto("silos-service", "1.0.0", "OK", 0L, 12)

        val estado = remoto.probarConexion(url).getOrThrow()

        estado.servicio shouldBe "silos-service"
        estado.silos shouldBe 12
    }
})
