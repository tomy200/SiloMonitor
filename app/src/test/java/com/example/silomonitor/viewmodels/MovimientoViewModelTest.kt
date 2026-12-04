package com.example.silomonitor.viewmodels

import androidx.lifecycle.SavedStateHandle
import com.example.silomonitor.model.EstadoSilo
import com.example.silomonitor.model.EventoUi
import com.example.silomonitor.model.ResultadoMovimiento
import com.example.silomonitor.model.Rol
import com.example.silomonitor.model.TipoMovimiento
import com.example.silomonitor.navigation.Rutas
import com.example.silomonitor.soporte.Simulacros
import com.example.silomonitor.soporte.siloDePrueba
import com.example.silomonitor.soporte.usarCorrutinasDePrueba
import com.example.silomonitor.viewmodel.MovimientoViewModel
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow

class MovimientoViewModelTest : FunSpec({

    val corrutinas = usarCorrutinasDePrueba()

    fun crear(s: Simulacros, tipo: String? = null): MovimientoViewModel {
        every { s.siloRepository.silo("P-01") } returns MutableStateFlow(siloDePrueba(nivelKg = 5_000.0, capacidadKg = 10_000.0))
        val argumentos = mutableMapOf<String, Any?>(Rutas.ARG_SILO_ID to "P-01")
        if (tipo != null) argumentos[Rutas.ARG_TIPO] = tipo
        val vm = MovimientoViewModel(s.application, SavedStateHandle(argumentos), s.contenedor)
        corrutinas.avanzar()
        return vm
    }

    fun resultado(enviado: Boolean?, alerta: Boolean = false) =
        ResultadoMovimiento(EstadoSilo.NORMAL, EstadoSilo.NORMAL, 60.0, alerta, enviado)

    test("toma el tipo de la ruta y el silo del repositorio") {
        val vm = crear(Simulacros(), tipo = "DESCARGA")
        vm.estado.value.tipo shouldBe TipoMovimiento.DESCARGA
        vm.estado.value.silo?.id shouldBe "P-01"
        vm.estado.value.maximoPermitidoKg shouldBe 5_000.0
    }

    test("no deja cargar más que la capacidad libre y exige motivo en las descargas") {
        val vm = crear(Simulacros())
        vm.onCantidadChange("6000")
        vm.guardar()
        vm.estado.value.errores.cantidad!! shouldContain "Supera la capacidad libre"

        vm.onTipoChange(TipoMovimiento.DESCARGA)
        vm.onCantidadChange("100")
        vm.estado.value.errores.observacion shouldBe "Indica el motivo de la descarga"
        vm.onObservacionChange("Alimento húmedo")
        vm.estado.value.errores.observacion.shouldBeNull()
    }

    test("muestra la vista previa del porcentaje resultante") {
        val vm = crear(Simulacros())
        vm.onCantidadChange("1000")
        vm.estado.value.porcentajeProyectado shouldBe 60.0
    }

    test("una carga válida se guarda, avisa que se sincronizó y vuelve atrás") {
        val s = Simulacros()
        coEvery { s.siloRepository.registrarMovimiento("P-01", TipoMovimiento.CARGA, 1_000.0, "", "Juan Pérez") } returns
            Result.success(resultado(enviado = true))
        val vm = crear(s)
        val eventos = corrutinas.recolectar(vm.eventos)

        vm.onCantidadChange("1000")
        vm.guardar()
        corrutinas.avanzar()

        vm.estado.value.guardadoExitoso shouldBe true
        vm.estado.value.mensajeExito!! shouldContain "Sincronizado con el servidor"
        eventos shouldContain EventoUi.Volver
    }

    test("sin conexión avisa que quedó guardado en el teléfono; con alerta vibra distinto") {
        val s = Simulacros()
        coEvery { s.siloRepository.registrarMovimiento(any(), any(), any(), any(), any()) } returns
            Result.success(resultado(enviado = false, alerta = true))
        val vm = crear(s)

        vm.onCantidadChange("1000")
        vm.guardar()
        corrutinas.avanzar()

        vm.estado.value.mensajeExito!! shouldContain "quedó guardado en el teléfono"
        vm.estado.value.mensajeExito!! shouldContain "Se generó una alerta"
        coVerify { s.retroalimentacion.alerta() }
    }

    test("en modo simulado el mensaje no menciona el servidor") {
        val s = Simulacros()
        coEvery { s.siloRepository.registrarMovimiento(any(), any(), any(), any(), any()) } returns
            Result.success(resultado(enviado = null))
        val vm = crear(s)
        vm.onCantidadChange("1000")
        vm.guardar()
        corrutinas.avanzar()
        vm.estado.value.mensajeExito!!.contains("servidor") shouldBe false
    }

    test("si el servidor rechaza el movimiento muestra su mensaje") {
        val s = Simulacros()
        coEvery { s.siloRepository.registrarMovimiento(any(), any(), any(), any(), any()) } returns
            Result.failure(IOException("La cantidad supera el alimento disponible"))
        val vm = crear(s)

        vm.onCantidadChange("1000")
        vm.guardar()
        corrutinas.avanzar()

        vm.estado.value.errorGeneral shouldBe "La cantidad supera el alimento disponible"
        vm.estado.value.guardando shouldBe false
    }

    test("la jefatura no puede registrar movimientos") {
        val s = Simulacros(rol = Rol.JEFATURA)
        val vm = crear(s)
        val eventos = corrutinas.recolectar(vm.eventos)

        vm.onCantidadChange("1000")
        vm.guardar()
        corrutinas.avanzar()

        eventos shouldContain EventoUi.MostrarMensaje("Tu rol no permite registrar movimientos")
        coVerify(exactly = 0) { s.siloRepository.registrarMovimiento(any(), any(), any(), any(), any()) }
    }
})
