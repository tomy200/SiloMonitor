package com.example.silomonitor.viewmodels

import com.example.silomonitor.data.seed.DatosSimulados
import com.example.silomonitor.model.EventoUi
import com.example.silomonitor.model.ResultadoLogin
import com.example.silomonitor.model.Rol
import com.example.silomonitor.model.Sesion
import com.example.silomonitor.soporte.Simulacros
import com.example.silomonitor.soporte.usarCorrutinasDePrueba
import com.example.silomonitor.viewmodel.LoginViewModel
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify

class LoginViewModelTest : FunSpec({

    val corrutinas = usarCorrutinasDePrueba()

    test("con el formulario vacío muestra los errores y no llama al repositorio") {
        val s = Simulacros()
        val vm = LoginViewModel(s.application, s.contenedor)

        vm.iniciarSesion()
        corrutinas.avanzar()

        vm.estado.value.errores.correo shouldBe "Ingresa tu correo electrónico"
        vm.estado.value.errores.clave shouldBe "Ingresa tu contraseña"
        vm.estado.value.intentosFallidos shouldBe 1
        coVerify(exactly = 0) { s.usuarioRepository.autenticar(any(), any(), any()) }
        coVerify { s.retroalimentacion.error() }
    }

    test("después del primer intento valida en vivo mientras se escribe") {
        val s = Simulacros()
        val vm = LoginViewModel(s.application, s.contenedor)

        vm.onCorreoChange("malo")
        vm.estado.value.errores.correo.shouldBeNull()
        vm.validarFormulario()
        vm.onCorreoChange("juan@granja.cl")
        vm.onClaveChange("123")

        vm.estado.value.errores.correo.shouldBeNull()
        vm.estado.value.errores.clave shouldBe "Debe tener al menos 6 caracteres"
    }

    test("un usuario de prueba completa el formulario y las opciones cambian") {
        val s = Simulacros()
        val vm = LoginViewModel(s.application, s.contenedor)
        val demo = DatosSimulados.usuariosDemo.first()

        vm.usarUsuarioDemo(demo)
        vm.onRecordarChange(false)
        vm.alternarMostrarClave()

        vm.estado.value.correo shouldBe demo.correo
        vm.estado.value.recordar shouldBe false
        vm.estado.value.mostrarClave shouldBe true
        vm.usuariosDemo.size shouldBe 3
    }

    test("con credenciales correctas navega al inicio") {
        val s = Simulacros()
        coEvery { s.usuarioRepository.autenticar("juan@granja.cl", "Clave123", true) } returns
            ResultadoLogin.Exito(Sesion("juan@granja.cl", "Juan", Rol.OPERARIO, true))
        val vm = LoginViewModel(s.application, s.contenedor)
        val eventos = corrutinas.recolectar(vm.eventos)

        vm.onCorreoChange("juan@granja.cl")
        vm.onClaveChange("Clave123")
        vm.iniciarSesion()
        corrutinas.avanzar()

        eventos shouldContain EventoUi.NavegarInicio
        vm.estado.value.cargando shouldBe false
        coVerify { s.retroalimentacion.exito() }
    }

    test("con credenciales incorrectas muestra el error general") {
        val s = Simulacros()
        coEvery { s.usuarioRepository.autenticar(any(), any(), any()) } returns ResultadoLogin.Error("Correo o contraseña incorrectos")
        val vm = LoginViewModel(s.application, s.contenedor)

        vm.onCorreoChange("juan@granja.cl")
        vm.onClaveChange("Clave123")
        vm.iniciarSesion()
        corrutinas.avanzar()

        vm.estado.value.errorGeneral.shouldNotBeNull() shouldBe "Correo o contraseña incorrectos"
        vm.estado.value.intentosFallidos shouldBe 1
    }
})
