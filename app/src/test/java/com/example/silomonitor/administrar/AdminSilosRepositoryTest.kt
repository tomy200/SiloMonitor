package com.example.silomonitor.administrar

import com.example.silomonitor.data.local.dao.GranjaDao
import com.example.silomonitor.data.local.dao.SiloDao
import com.example.silomonitor.data.local.entity.SiloEntity
import com.example.silomonitor.data.preferences.PreferenciasDataStore
import com.example.silomonitor.data.remote.MonitoreoRemoto
import com.example.silomonitor.domain.errores.ServidorRechazoException
import com.example.silomonitor.data.remote.dto.GranjaRemotaDto
import com.example.silomonitor.data.remote.dto.SiloRemotoDto
import com.example.silomonitor.model.DatosSilo
import com.example.silomonitor.model.EstadoSilo
import com.example.silomonitor.repository.AdminSilosRepository
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow

/** Repositorio del CRUD: llama al microservicio y copia cada cambio en Room (ambos simulados con MockK). */
class AdminSilosRepositoryTest : FunSpec({

    val url = "http://localhost:8080/"

    fun remoto(id: String, nivel: Double = 1_000.0) =
        SiloRemotoDto(id, 1, "Granja El Peumo", "Silo $id", "Inicio", 10_000.0, nivel, 400.0, nivel / 100, "CRITICO", 5L)

    class Contexto(usarServidor: Boolean = true) {
        val remoto = mockk<MonitoreoRemoto>()
        val siloDao = mockk<SiloDao>(relaxed = true)
        val granjaDao = mockk<GranjaDao>(relaxed = true)
        val preferencias = mockk<PreferenciasDataStore> {
            every { this@mockk.usarServidor } returns MutableStateFlow(usarServidor)
            every { urlServidor } returns MutableStateFlow("http://localhost:8080/")
        }
        val repositorio = AdminSilosRepository(remoto, preferencias, siloDao, granjaDao)
    }

    test("Read: trae granjas y silos, agrega los nuevos a Room y quita los que ya no existen") {
        val c = Contexto()
        coEvery { c.remoto.listarGranjas(url) } returns listOf(GranjaRemotaDto(1, "Granja El Peumo", "Melipilla"))
        coEvery { c.remoto.listarSilos(url) } returns listOf(remoto("P-01"), remoto("P-09"))
        coEvery { c.siloDao.obtenerTodos() } returns listOf(
            SiloEntity("P-01", 1, "Viejo", "Inicio", 10_000.0, 1_200.0, 400.0, 0L),
            SiloEntity("X-99", 1, "Borrado", "Inicio", 10_000.0, 1_200.0, 400.0, 0L)
        )

        val (silos, granjas) = c.repositorio.cargar().getOrThrow()

        silos.map { it.id } shouldBe listOf("P-01", "P-09")
        silos.first().estado shouldBe EstadoSilo.CRITICO
        granjas.single().nombre shouldBe "Granja El Peumo"
        coVerify { c.siloDao.guardar(match { it.id == "P-01" && it.nombre == "Silo P-01" && it.nivelKg == 1_200.0 }) }
        coVerify { c.siloDao.guardar(match { it.id == "P-09" }) }
        coVerify { c.siloDao.eliminar("X-99") }
    }

    test("Create, Update y Delete copian el cambio en Room") {
        val c = Contexto()
        val datos = DatosSilo("P-09", 1, "Silo P-09", "Inicio", 10_000.0, 1_000.0, 400.0)
        coEvery { c.remoto.crearSilo(url, any()) } returns remoto("P-09")
        coEvery { c.remoto.actualizarSilo(url, "P-09", any()) } returns remoto("P-09")
        coEvery { c.remoto.eliminarSilo(url, "P-09") } returns Unit
        coEvery { c.siloDao.obtener("P-09") } returnsMany listOf(null, SiloEntity("P-09", 1, "x", "y", 1.0, 1.0, 1.0, 0L))

        c.repositorio.crear(datos).getOrThrow().id shouldBe "P-09"
        c.repositorio.actualizar(datos).getOrThrow().id shouldBe "P-09"
        c.repositorio.actualizar(datos).getOrThrow().id shouldBe "P-09"
        c.repositorio.eliminar("P-09").isSuccess shouldBe true

        coVerify(exactly = 3) { c.siloDao.guardar(any()) }
        coVerify { c.siloDao.eliminar("P-09") }
    }

    test("si el servidor rechaza un cambio, Room no se toca") {
        val c = Contexto()
        coEvery { c.remoto.eliminarSilo(url, "P-01") } throws ServidorRechazoException("No existe el silo P-01", 404)

        val resultado = c.repositorio.eliminar("P-01")

        resultado.exceptionOrNull().shouldBeInstanceOf<ServidorRechazoException>()
        coVerify(exactly = 0) { c.siloDao.eliminar(any()) }
    }

    test("con el microservicio desactivado pide activarlo") {
        val c = Contexto(usarServidor = false)
        c.repositorio.cargar().exceptionOrNull()!!.message shouldBe
            "Activa el microservicio en Perfil → Servidor para administrar silos"
    }
})
