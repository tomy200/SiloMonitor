package com.example.silomonitor.viewmodels

import androidx.lifecycle.SavedStateHandle
import com.example.silomonitor.data.local.entity.AlertaEntity
import com.example.silomonitor.data.local.entity.AlertaDetalle
import com.example.silomonitor.data.local.entity.GranjaEntity
import com.example.silomonitor.data.local.entity.MovimientoEntity
import com.example.silomonitor.model.EstadoSilo
import com.example.silomonitor.model.EventoUi
import com.example.silomonitor.model.FiltroAlertas
import com.example.silomonitor.model.ResultadoSincronizacion
import com.example.silomonitor.model.Rol
import com.example.silomonitor.navigation.Rutas
import com.example.silomonitor.soporte.Simulacros
import com.example.silomonitor.soporte.siloDePrueba
import com.example.silomonitor.soporte.usarCorrutinasDePrueba
import com.example.silomonitor.viewmodel.AlertasViewModel
import com.example.silomonitor.viewmodel.DetalleSiloViewModel
import com.example.silomonitor.viewmodel.ResumenViewModel
import com.example.silomonitor.viewmodel.SilosViewModel
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow

/** ViewModels de las pantallas de consulta: Resumen, Silos, Alertas y Detalle. */
class ListasViewModelsTest : FunSpec({

    val corrutinas = usarCorrutinasDePrueba()

    val granjas = listOf(GranjaEntity(1, "Granja El Peumo", "Melipilla"), GranjaEntity(2, "Granja Santa Elena", "San Pedro"))
    val silos = listOf(
        siloDePrueba("P-01", nivelKg = 8_000.0, estado = EstadoSilo.NORMAL, diasRestantes = 16),
        siloDePrueba("P-02", nivelKg = 2_500.0, estado = EstadoSilo.ADVERTENCIA, diasRestantes = 5),
        siloDePrueba("E-01", nivelKg = 1_000.0, estado = EstadoSilo.CRITICO, granjaId = 2, diasRestantes = 2)
    )

    fun simulacrosConDatos(rol: Rol = Rol.SUPERVISOR) = Simulacros(rol).also { s ->
        every { s.siloRepository.silos } returns MutableStateFlow(silos)
        every { s.siloRepository.granjas } returns MutableStateFlow(granjas)
        every { s.siloRepository.ultimaSincronizacion } returns MutableStateFlow(123L)
        every { s.siloRepository.sincronizando } returns MutableStateFlow(false)
    }

    test("el resumen cuenta silos por estado y ordena la prioridad de reposición") {
        val s = simulacrosConDatos()
        val vm = ResumenViewModel(s.application, s.contenedor)
        corrutinas.recolectar(vm.estado)

        val estado = vm.estado.value
        estado.totalSilos shouldBe 3
        estado.criticos shouldBe 1
        estado.advertencias shouldBe 1
        estado.nombreUsuario shouldBe "Juan Pérez"
        estado.prioridadReposicion.map { it.id } shouldBe listOf("E-01", "P-02")
        estado.granjas.first { it.id == 2 }.peorEstado shouldBe EstadoSilo.CRITICO
        estado.ultimaSincronizacion shouldBe 123L
    }

    test("actualizar desde el resumen informa el origen y las alertas nuevas") {
        val s = simulacrosConDatos()
        coEvery { s.siloRepository.sincronizar() } returnsMany listOf(
            Result.success(ResultadoSincronizacion(3, 2, desdeServidor = true)),
            Result.success(ResultadoSincronizacion(3, 0, desdeServidor = false)),
            Result.failure(IOException("No se pudo conectar con el servidor"))
        )
        val vm = ResumenViewModel(s.application, s.contenedor)
        val eventos = corrutinas.recolectar(vm.eventos)

        repeat(3) { vm.sincronizar(); corrutinas.avanzar() }

        eventos shouldContain EventoUi.MostrarMensaje("Datos actualizados desde el microservicio · 2 alerta(s) nueva(s)")
        eventos shouldContain EventoUi.MostrarMensaje("Datos actualizados (modo simulado)")
        eventos shouldContain EventoUi.MostrarMensaje("No se pudo conectar con el servidor. Se muestran los datos guardados en el teléfono")
    }

    test("la lista de silos filtra por granja y por estado") {
        val s = simulacrosConDatos()
        val vm = SilosViewModel(s.application, s.contenedor)
        corrutinas.recolectar(vm.estado)

        vm.seleccionarGranja(1)
        corrutinas.avanzar()
        vm.estado.value.silos shouldHaveSize 2
        vm.seleccionarEstado(EstadoSilo.ADVERTENCIA)
        corrutinas.avanzar()
        vm.estado.value.silos.map { it.id } shouldBe listOf("P-02")
        vm.limpiarFiltros()
        corrutinas.avanzar()
        vm.estado.value.silos shouldHaveSize 3
        vm.estado.value.totalSinFiltro shouldBe 3
    }

    test("deslizar para actualizar en Silos avisa el resultado") {
        val s = simulacrosConDatos()
        coEvery { s.siloRepository.sincronizar() } returnsMany listOf(
            Result.success(ResultadoSincronizacion(3, 1, desdeServidor = true)),
            Result.failure(IOException(""))
        )
        val vm = SilosViewModel(s.application, s.contenedor)
        val eventos = corrutinas.recolectar(vm.eventos)

        repeat(2) { vm.sincronizar(); corrutinas.avanzar() }

        eventos shouldContain EventoUi.MostrarMensaje("Datos actualizados desde el microservicio · 1 alerta(s) nueva(s)")
        eventos shouldContain EventoUi.MostrarMensaje("Sin conexión. Se muestran los datos guardados en el teléfono")
        coVerify { s.retroalimentacion.error() }
    }

    fun alerta(id: Long, atendida: Boolean) =
        AlertaDetalle(AlertaEntity(id, "P-01", "CRITICO", 15.0, "Mensaje", 0L, atendida), "Silo P-01", "Granja El Peumo")

    test("las alertas se separan en activas y atendidas; el supervisor puede atenderlas") {
        val s = simulacrosConDatos()
        every { s.siloRepository.alertas } returns MutableStateFlow(listOf(alerta(1, false), alerta(2, true), alerta(3, false)))
        val vm = AlertasViewModel(s.application, s.contenedor)
        val eventos = corrutinas.recolectar(vm.eventos)
        corrutinas.recolectar(vm.estado)

        vm.estado.value.activas shouldBe 2
        vm.estado.value.alertas shouldHaveSize 2
        vm.cambiarFiltro(FiltroAlertas.ATENDIDAS)
        corrutinas.avanzar()
        vm.estado.value.alertas shouldHaveSize 1
        vm.cambiarFiltro(FiltroAlertas.TODAS)
        corrutinas.avanzar()
        vm.estado.value.alertas shouldHaveSize 3

        vm.atender(1)
        corrutinas.avanzar()
        coVerify { s.siloRepository.atenderAlerta(1, "Juan Pérez") }
        eventos shouldContain EventoUi.MostrarMensaje("Alerta marcada como atendida")
    }

    test("un operario no puede atender alertas") {
        val s = simulacrosConDatos(Rol.OPERARIO)
        every { s.siloRepository.alertas } returns MutableStateFlow(emptyList())
        val vm = AlertasViewModel(s.application, s.contenedor)
        val eventos = corrutinas.recolectar(vm.eventos)

        vm.atender(1)
        corrutinas.avanzar()

        eventos shouldContain EventoUi.MostrarMensaje("Solo un supervisor puede marcar alertas como atendidas")
        coVerify(exactly = 0) { s.siloRepository.atenderAlerta(any(), any()) }
    }

    test("el detalle arma el historial con los movimientos recientes y el nivel actual") {
        val s = simulacrosConDatos()
        val ahora = System.currentTimeMillis()
        val silo = siloDePrueba("P-01", nivelKg = 6_000.0).copy(ultimaActualizacion = ahora)
        every { s.siloRepository.silo("P-01") } returns MutableStateFlow(silo)
        every { s.siloRepository.movimientos("P-01") } returns MutableStateFlow(
            listOf(
                MovimientoEntity(1, "P-01", "CONSUMO", 500.0, 5_000.0, ahora - 3_600_000, "", "Sensor"),
                MovimientoEntity(2, "P-01", "CONSUMO", 500.0, 9_000.0, ahora - 30L * 86_400_000, "", "Sensor")
            )
        )
        every { s.siloRepository.incidencias("P-01") } returns MutableStateFlow(emptyList())
        val vm = DetalleSiloViewModel(s.application, SavedStateHandle(mapOf(Rutas.ARG_SILO_ID to "P-01")), s.contenedor)
        corrutinas.recolectar(vm.estado)

        vm.siloId shouldBe "P-01"
        vm.estado.value.historial.map { it.porcentaje } shouldBe listOf(50f, 60f)
        vm.estado.value.rol shouldBe Rol.SUPERVISOR
    }

    test("si el silo no existe el historial queda vacío") {
        val s = simulacrosConDatos()
        every { s.siloRepository.silo(any()) } returns MutableStateFlow(null)
        every { s.siloRepository.movimientos(any()) } returns MutableStateFlow(emptyList())
        every { s.siloRepository.incidencias(any()) } returns MutableStateFlow(emptyList())
        val vm = DetalleSiloViewModel(s.application, SavedStateHandle(), s.contenedor)
        corrutinas.recolectar(vm.estado)
        vm.estado.value.historial shouldHaveSize 0
    }
})
