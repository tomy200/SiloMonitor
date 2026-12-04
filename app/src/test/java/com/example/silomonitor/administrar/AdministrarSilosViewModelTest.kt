package com.example.silomonitor.administrar

import com.example.silomonitor.model.DatosSilo
import com.example.silomonitor.model.EstadoSilo
import com.example.silomonitor.model.GranjaOpcion
import com.example.silomonitor.model.SiloAdmin
import com.example.silomonitor.repository.AdminSilosRepository
import com.example.silomonitor.soporte.usarCorrutinasDePrueba
import com.example.silomonitor.viewmodel.AdministrarSilosViewModel
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.IOException

/** CRUD de silos desde la app: el repositorio (que habla con el microservicio) se simula con MockK. */
class AdministrarSilosViewModelTest : FunSpec({

    val corrutinas = usarCorrutinasDePrueba()

    val granjas = listOf(GranjaOpcion(1, "Granja El Peumo"), GranjaOpcion(2, "Granja Santa Elena"))
    fun silo(id: String, nivel: Double = 5_000.0) =
        SiloAdmin(id, 1, "Granja El Peumo", "Silo $id", "Inicio", 10_000.0, nivel, 400.0, nivel / 100, EstadoSilo.NORMAL)

    fun crear(repo: AdminSilosRepository = mockk()): Pair<AdministrarSilosViewModel, AdminSilosRepository> {
        coEvery { repo.cargar() } returns Result.success(listOf(silo("P-01"), silo("P-02")) to granjas)
        val vm = AdministrarSilosViewModel(repo)
        corrutinas.avanzar()
        return vm to repo
    }

    test("Read: al abrir carga los silos y las granjas del servidor") {
        val (vm, _) = crear()
        vm.estado.value.cargando shouldBe false
        vm.estado.value.silos shouldHaveSize 2
        vm.estado.value.granjas shouldBe granjas
    }

    test("si el servidor no responde muestra el error y permite reintentar") {
        val repo = mockk<AdminSilosRepository>()
        coEvery { repo.cargar() } returns Result.failure(IOException("No se pudo conectar con el servidor"))
        val vm = AdministrarSilosViewModel(repo)
        corrutinas.avanzar()
        vm.estado.value.error shouldBe "No se pudo conectar con el servidor"

        coEvery { repo.cargar() } returns Result.success(emptyList<SiloAdmin>() to granjas)
        vm.cargar()
        corrutinas.avanzar()
        vm.estado.value.error.shouldBeNull()
    }

    test("Create: valida el formulario antes de enviarlo") {
        val (vm, repo) = crear()
        vm.abrirNuevo()
        vm.estado.value.formulario!!.granjaId shouldBe 1

        vm.editarFormulario { it.copy(codigo = "P-01", capacidad = "abc") }
        vm.guardar()

        val errores = vm.estado.value.formulario!!.errores
        errores.codigo shouldBe "Ya existe un silo con ese código"
        errores.capacidad shouldBe "Ingresa solo números (máximo 2 decimales)"
        errores.nombre shouldBe "Ingresa el nombre del silo"
        coVerify(exactly = 0) { repo.crear(any()) }

        // Con validación en vivo, el error desaparece al corregir
        vm.editarFormulario { it.copy(codigo = "P-05") }
        vm.estado.value.formulario!!.errores.codigo.shouldBeNull()
    }

    test("Create: con datos válidos crea el silo y lo agrega a la lista") {
        val (vm, repo) = crear()
        coEvery { repo.crear(any()) } returns Result.success(silo("P-05", nivel = 2_500.5))
        val mensajes = corrutinas.recolectar(vm.mensajes)

        vm.abrirNuevo()
        vm.editarFormulario {
            it.copy(codigo = "p-05", nombre = "Silo norte", tipoAlimento = "Inicio", capacidad = "10000", nivel = "2500,5", consumo = "400")
        }
        vm.guardar()
        corrutinas.avanzar()

        coVerify { repo.crear(DatosSilo("P-05", 1, "Silo norte", "Inicio", 10_000.0, 2_500.5, 400.0)) }
        vm.estado.value.formulario.shouldBeNull()
        vm.estado.value.silos.map { it.id } shouldBe listOf("P-01", "P-02", "P-05")
        mensajes shouldContain "Silo P-05 creado en el servidor"
    }

    test("Create: si el servidor lo rechaza, el formulario sigue abierto con el mensaje") {
        val (vm, repo) = crear()
        coEvery { repo.crear(any()) } returns Result.failure(IllegalStateException("Ya existe un silo con el código P-05"))
        vm.abrirNuevo()
        vm.editarFormulario {
            it.copy(codigo = "P-05", nombre = "Silo norte", tipoAlimento = "Inicio", capacidad = "10000", nivel = "0", consumo = "400")
        }
        vm.guardar()
        corrutinas.avanzar()
        vm.estado.value.formulario!!.errorGeneral shouldBe "Ya existe un silo con el código P-05"
        vm.estado.value.formulario!!.guardando shouldBe false
    }

    test("Update: edita un silo sin dejar la capacidad bajo el alimento actual") {
        val (vm, repo) = crear()
        coEvery { repo.actualizar(any()) } returns Result.success(silo("P-01").copy(nombre = "Silo renombrado"))
        val mensajes = corrutinas.recolectar(vm.mensajes)

        vm.abrirEdicion(silo("P-01"))
        val formulario = vm.estado.value.formulario.shouldNotBeNull()
        formulario.esNuevo shouldBe false
        formulario.capacidad shouldBe "10000"

        vm.editarFormulario { it.copy(capacidad = "4000") }
        vm.guardar()
        vm.estado.value.formulario!!.errores.capacidad!!.startsWith("No puede ser menor") shouldBe true

        vm.editarFormulario { it.copy(capacidad = "12000", nombre = "Silo renombrado") }
        vm.guardar()
        corrutinas.avanzar()

        coVerify { repo.actualizar(DatosSilo("P-01", 1, "Silo renombrado", "Inicio", 12_000.0, 5_000.0, 400.0)) }
        vm.estado.value.silos.first { it.id == "P-01" }.nombre shouldBe "Silo renombrado"
        mensajes shouldContain "Silo P-01 actualizado"
    }

    test("Delete: pide confirmación y luego elimina") {
        val (vm, repo) = crear()
        coEvery { repo.eliminar("P-02") } returns Result.success(Unit)
        val mensajes = corrutinas.recolectar(vm.mensajes)

        vm.pedirEliminar(silo("P-02"))
        vm.cancelarEliminar()
        vm.estado.value.siloAEliminar.shouldBeNull()

        vm.pedirEliminar(silo("P-02"))
        vm.confirmarEliminacion()
        corrutinas.avanzar()

        vm.estado.value.silos.map { it.id } shouldBe listOf("P-01")
        mensajes shouldContain "Silo P-02 eliminado"
    }

    test("Delete: si falla, mantiene el silo y avisa") {
        val (vm, repo) = crear()
        coEvery { repo.eliminar(any()) } returns Result.failure(IOException("No se pudo conectar con el servidor"))
        val mensajes = corrutinas.recolectar(vm.mensajes)

        vm.pedirEliminar(silo("P-02"))
        vm.confirmarEliminacion()
        corrutinas.avanzar()

        vm.estado.value.silos shouldHaveSize 2
        mensajes shouldContain "No se pudo conectar con el servidor"
    }

    test("cerrar el formulario y formatear números") {
        val (vm, _) = crear()
        vm.abrirNuevo()
        vm.cerrarFormulario()
        vm.estado.value.formulario.shouldBeNull()
        vm.guardar() // sin formulario no hace nada
        AdministrarSilosViewModel.numero(12_000.0) shouldBe "12000"
        AdministrarSilosViewModel.numero(12.5) shouldBe "12.5"
    }
})
