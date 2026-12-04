package com.example.silomonitor.viewmodels

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import com.example.silomonitor.model.EventoUi
import com.example.silomonitor.model.Prioridad
import com.example.silomonitor.model.Rol
import com.example.silomonitor.model.TipoIncidencia
import com.example.silomonitor.navigation.Rutas
import com.example.silomonitor.soporte.Simulacros
import com.example.silomonitor.soporte.siloDePrueba
import com.example.silomonitor.soporte.usarCorrutinasDePrueba
import com.example.silomonitor.util.ImagenHelper
import com.example.silomonitor.viewmodel.IncidenciaViewModel
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.mockkStatic
import io.mockk.runs
import io.mockk.unmockkAll
import io.mockk.verify
import kotlinx.coroutines.flow.MutableStateFlow

class IncidenciaViewModelTest : FunSpec({

    val corrutinas = usarCorrutinasDePrueba()

    // La cámara y la galería usan archivos de Android: se simulan con MockK
    val uriFoto = mockk<Uri>()
    beforeTest {
        mockkStatic(Uri::class)
        every { Uri.parse(any()) } returns uriFoto
        mockkObject(ImagenHelper)
        every { ImagenHelper.eliminar(any(), any()) } just runs
        every { ImagenHelper.crearUriParaFoto(any(), any()) } returns uriFoto
        every { uriFoto.toString() } returns "content://foto/1"
    }
    afterTest { unmockkAll() }

    fun crear(s: Simulacros): IncidenciaViewModel {
        every { s.siloRepository.silo("P-01") } returns MutableStateFlow(siloDePrueba())
        val vm = IncidenciaViewModel(s.application, SavedStateHandle(mapOf(Rutas.ARG_SILO_ID to "P-01")), s.contenedor)
        corrutinas.avanzar()
        return vm
    }

    test("exige tipo, descripción y, si la prioridad es alta, una foto") {
        val vm = crear(Simulacros())

        vm.onPrioridadChange(Prioridad.ALTA)
        vm.guardar()
        corrutinas.avanzar()

        vm.estado.value.errores.tipo shouldBe "Selecciona el tipo de incidencia"
        vm.estado.value.errores.descripcion shouldBe "Describe la incidencia"
        vm.estado.value.errores.foto shouldBe "Las incidencias de prioridad alta requieren una foto como evidencia"
        vm.estado.value.intentosFallidos shouldBe 1
    }

    test("la foto de la cámara se guarda y se puede quitar") {
        val vm = crear(Simulacros())

        vm.crearUriParaCamara() shouldBe uriFoto
        vm.onResultadoCamara(exito = true)
        vm.estado.value.fotoUri shouldBe "content://foto/1"

        vm.quitarFoto()
        vm.estado.value.fotoUri.shouldBeNull()
        verify { ImagenHelper.eliminar(any(), uriFoto) }
    }

    test("si se cancela la cámara se borra el archivo vacío") {
        val vm = crear(Simulacros())
        vm.crearUriParaCamara()
        vm.onResultadoCamara(exito = false)
        vm.onResultadoCamara(exito = true) // sin foto pendiente no hace nada
        vm.estado.value.fotoUri.shouldBeNull()
        verify(exactly = 1) { ImagenHelper.eliminar(any(), uriFoto) }
    }

    test("una imagen de la galería se copia; si falla, avisa") {
        val vm = crear(Simulacros())
        val eventos = corrutinas.recolectar(vm.eventos)
        coEvery { ImagenHelper.copiarDesdeGaleria(any(), any(), any()) } returnsMany listOf(uriFoto, null)

        vm.onImagenGaleria(uriFoto)
        corrutinas.avanzar()
        vm.estado.value.fotoUri shouldBe "content://foto/1"

        vm.onImagenGaleria(uriFoto)
        corrutinas.avanzar()
        eventos shouldContain EventoUi.MostrarMensaje("No se pudo cargar la imagen seleccionada")
    }

    test("una incidencia válida se guarda y vuelve atrás") {
        val s = Simulacros()
        coEvery { s.siloRepository.reportarIncidencia(any(), any(), any(), any(), any(), any()) } returns Result.success(1L)
        val vm = crear(s)
        val eventos = corrutinas.recolectar(vm.eventos)

        vm.onTipoChange(TipoIncidencia.FUGA)
        vm.onDescripcionChange("Hay alimento en el suelo junto al silo")
        vm.guardar()
        corrutinas.avanzar()

        vm.estado.value.guardadoExitoso shouldBe true
        eventos shouldContain EventoUi.Volver
        coVerify { s.siloRepository.reportarIncidencia("P-01", TipoIncidencia.FUGA, Prioridad.MEDIA, any(), null, "Juan Pérez") }
    }

    test("si no se puede guardar, avisa al usuario") {
        val s = Simulacros()
        coEvery { s.siloRepository.reportarIncidencia(any(), any(), any(), any(), any(), any()) } returns
            Result.failure(IllegalStateException("error"))
        val vm = crear(s)
        val eventos = corrutinas.recolectar(vm.eventos)

        vm.onTipoChange(TipoIncidencia.FUGA)
        vm.onDescripcionChange("Hay alimento en el suelo junto al silo")
        vm.guardar()
        corrutinas.avanzar()

        eventos shouldContain EventoUi.MostrarMensaje("No se pudo guardar la incidencia. Intenta nuevamente.")
    }

    test("la jefatura no puede reportar incidencias") {
        val vm = crear(Simulacros(rol = Rol.JEFATURA))
        val eventos = corrutinas.recolectar(vm.eventos)
        vm.guardar()
        corrutinas.avanzar()
        eventos shouldContain EventoUi.MostrarMensaje("Tu rol no permite reportar incidencias")
    }
})
