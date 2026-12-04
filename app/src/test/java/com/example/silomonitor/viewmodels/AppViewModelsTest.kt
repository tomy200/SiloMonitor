package com.example.silomonitor.viewmodels

import android.net.Uri
import com.example.silomonitor.data.local.entity.UsuarioEntity
import com.example.silomonitor.model.EventoUi
import com.example.silomonitor.model.Rol
import com.example.silomonitor.model.Sesion
import com.example.silomonitor.navigation.NavigationEvent
import com.example.silomonitor.navigation.Screen
import com.example.silomonitor.soporte.Simulacros
import com.example.silomonitor.soporte.usarCorrutinasDePrueba
import com.example.silomonitor.util.ImagenHelper
import com.example.silomonitor.util.NotificacionHelper
import com.example.silomonitor.viewmodel.MainViewModel
import com.example.silomonitor.viewmodel.PerfilViewModel
import com.example.silomonitor.viewmodel.SplashViewModel
import androidx.lifecycle.SavedStateHandle
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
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

/** ViewModels generales: Splash (a dónde ir al abrir), Main (navegación) y Perfil (preferencias y foto). */
class AppViewModelsTest : FunSpec({

    val corrutinas = usarCorrutinasDePrueba()
    afterTest { unmockkAll() }

    test("el splash va al resumen si la sesión se recuerda") {
        val s = Simulacros(Rol.OPERARIO)
        val vm = SplashViewModel(s.application, s.contenedor)
        corrutinas.avanzar()
        vm.destino.value shouldBe Screen.Resumen
        coVerify { s.siloRepository.inicializarSiEsNecesario() }
    }

    test("el splash va al login y cierra la sesión si no se pidió recordarla") {
        val s = Simulacros()
        s.sesion.value = Sesion("juan@granja.cl", "Juan", Rol.OPERARIO, recordar = false)
        val vm = SplashViewModel(s.application, s.contenedor)
        corrutinas.avanzar()
        vm.destino.value shouldBe Screen.Login
        coVerify { s.preferencias.cerrarSesion() }
    }

    test("el MainViewModel emite los eventos de navegación") {
        val s = Simulacros()
        every { s.siloRepository.alertasActivas } returns MutableStateFlow(4)
        val vm = MainViewModel(s.application, s.contenedor)
        val eventos = corrutinas.recolectar(vm.navigationEvents)
        corrutinas.recolectar(vm.alertasActivas)

        vm.navigateTo(Screen.Silos)
        vm.navegarPestana(Screen.Alertas)
        vm.navigateBack()
        vm.navigateUp()
        corrutinas.avanzar()

        eventos.size shouldBe 4
        eventos[0].shouldBeInstanceOf<NavigationEvent.NavigateTo>().route shouldBe Screen.Silos
        eventos[1].shouldBeInstanceOf<NavigationEvent.NavigateTo>().guardarEstado shouldBe true
        eventos shouldContain NavigationEvent.PopBackStack
        eventos shouldContain NavigationEvent.NavigateUp
        vm.alertasActivas.value shouldBe 4
        vm.sesion.value?.rol shouldBe Rol.SUPERVISOR
    }

    fun perfil(s: Simulacros): PerfilViewModel {
        every { s.usuarioRepository.observarUsuario(any()) } returns
            MutableStateFlow(UsuarioEntity("juan@granja.cl", "Juan Pérez", "SUPERVISOR", "hash", "content://vieja"))
        return PerfilViewModel(s.application, SavedStateHandle(), s.contenedor)
    }

    test("el perfil muestra los datos de la sesión y guarda las preferencias con confirmación") {
        val s = Simulacros()
        val vm = perfil(s)
        corrutinas.recolectar(vm.estado)
        val mensajes = corrutinas.recolectar(vm.mensajeGuardado)

        vm.estado.value.nombre shouldBe "Juan Pérez"
        vm.estado.value.fotoUri shouldBe "content://vieja"

        vm.cambiarTema(true)
        vm.cambiarNotificaciones(false)
        vm.cambiarVibracion(true)
        vm.cambiarSimulacionSinConexion(true)
        corrutinas.avanzar()

        coVerify { s.preferencias.guardarTemaOscuro(true) }
        coVerify { s.preferencias.guardarNotificaciones(false) }
        coVerify { s.preferencias.guardarSimularSinConexion(true) }
        verify { s.retroalimentacion.probar() }
        mensajes shouldContain "Modo sin conexión simulado activado"
        vm.mensajeGuardado.value.shouldBeNull() // se oculta solo después de 2 segundos
    }

    test("la foto de perfil de la cámara reemplaza a la anterior; quitarla la borra") {
        val s = Simulacros()
        val uri = mockk<Uri>()
        mockkStatic(Uri::class)
        every { Uri.parse(any()) } returns uri
        mockkObject(ImagenHelper)
        every { ImagenHelper.crearUriParaFoto(any(), "perfil") } returns uri
        every { ImagenHelper.eliminar(any(), any()) } just runs
        every { uri.toString() } returns "content://nueva"
        val vm = perfil(s)

        vm.crearUriParaCamara() shouldBe uri
        vm.onResultadoCamara(true)
        corrutinas.avanzar()
        coVerify { s.usuarioRepository.actualizarFoto("juan@granja.cl", "content://nueva") }

        vm.quitarFoto()
        corrutinas.avanzar()
        coVerify { s.usuarioRepository.actualizarFoto("juan@granja.cl", null) }

        vm.crearUriParaCamara()
        vm.onResultadoCamara(false)
        verify(atLeast = 1) { ImagenHelper.eliminar(any(), uri) }
    }

    test("galería, notificación de prueba, restablecer datos y cerrar sesión") {
        val s = Simulacros()
        val uri = mockk<Uri>()
        mockkObject(ImagenHelper)
        coEvery { ImagenHelper.copiarDesdeGaleria(any(), any(), "perfil") } returns null
        mockkObject(NotificacionHelper)
        every { NotificacionHelper.tienePermiso(any()) } returnsMany listOf(false, true)
        every { NotificacionHelper.mostrarAlerta(any(), any(), any(), any()) } just runs
        val vm = perfil(s)
        val eventos = corrutinas.recolectar(vm.eventos)

        vm.onImagenGaleria(uri)
        vm.enviarNotificacionPrueba()
        vm.enviarNotificacionPrueba()
        vm.restablecerDatos()
        vm.mostrarMensaje("Hola")
        vm.cerrarSesion()
        corrutinas.avanzar()

        eventos shouldContain EventoUi.MostrarMensaje("No se pudo cargar la imagen seleccionada")
        eventos shouldContain EventoUi.MostrarMensaje("Debes permitir las notificaciones para recibir alertas")
        eventos shouldContain EventoUi.MostrarMensaje("Notificación enviada")
        eventos shouldContain EventoUi.MostrarMensaje("Datos de demostración restablecidos")
        eventos shouldContain EventoUi.SesionCerrada
        coVerify { s.siloRepository.restablecerDatos() }
        coVerify { s.usuarioRepository.cerrarSesion() }
    }
})
