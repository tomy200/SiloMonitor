package com.example.silomonitor.viewmodels

import com.example.silomonitor.model.EventoUi
import com.example.silomonitor.model.ResultadoLogin
import com.example.silomonitor.model.Rol
import com.example.silomonitor.model.Sesion
import com.example.silomonitor.soporte.Simulacros
import com.example.silomonitor.soporte.usarCorrutinasDePrueba
import com.example.silomonitor.viewmodel.RegistroViewModel
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify

class RegistroViewModelTest : FunSpec({

    val corrutinas = usarCorrutinasDePrueba()

    fun llenar(vm: RegistroViewModel) {
        vm.onNombreChange("Ana Rojas")
        vm.onCorreoChange("ana@granja.cl")
        vm.onClaveChange("Clave1234")
        vm.onConfirmarClaveChange("Clave1234")
        vm.onRolChange(Rol.OPERARIO)
    }

    test("sin datos marca todos los campos y no registra") {
        val s = Simulacros(rol = null)
        val vm = RegistroViewModel(s.application, s.contenedor)

        vm.registrar()
        corrutinas.avanzar()

        val errores = vm.estado.value.errores
        errores.nombre shouldBe "Ingresa tu nombre completo"
        errores.rol shouldBe "Selecciona en qué te desempeñarás"
        vm.estado.value.intentosFallidos shouldBe 1
        coVerify(exactly = 0) { s.usuarioRepository.registrar(any(), any(), any(), any()) }
    }

    test("valida en vivo que las contraseñas coincidan") {
        val s = Simulacros(rol = null)
        val vm = RegistroViewModel(s.application, s.contenedor)
        vm.validarFormulario()

        vm.onClaveChange("Clave1234")
        vm.onConfirmarClaveChange("Clave9999")
        vm.alternarMostrarClave()

        vm.estado.value.errores.confirmarClave shouldBe "Las contraseñas no coinciden"
        vm.estado.value.mostrarClave shouldBe true
    }

    test("con datos válidos crea la cuenta y entra a la app") {
        val s = Simulacros(rol = null)
        coEvery { s.usuarioRepository.registrar("Ana Rojas", "ana@granja.cl", "Clave1234", Rol.OPERARIO) } returns
            ResultadoLogin.Exito(Sesion("ana@granja.cl", "Ana Rojas", Rol.OPERARIO, true))
        val vm = RegistroViewModel(s.application, s.contenedor)
        val eventos = corrutinas.recolectar(vm.eventos)

        llenar(vm)
        vm.registrar()
        corrutinas.avanzar()

        eventos shouldContain EventoUi.NavegarInicio
        vm.estado.value.errorGeneral.shouldBeNull()
    }

    test("si el correo ya existe lo muestra en el campo correo") {
        val s = Simulacros(rol = null)
        coEvery { s.usuarioRepository.registrar(any(), any(), any(), any()) } returns
            ResultadoLogin.Error("Ya existe una cuenta con ese correo")
        val vm = RegistroViewModel(s.application, s.contenedor)

        llenar(vm)
        vm.registrar()
        corrutinas.avanzar()

        vm.estado.value.errores.correo shouldBe "Ya existe una cuenta con ese correo"
        vm.estado.value.intentosFallidos shouldBe 1
    }
})
