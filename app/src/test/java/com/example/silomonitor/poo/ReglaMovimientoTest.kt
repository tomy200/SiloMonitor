package com.example.silomonitor.poo

import com.example.silomonitor.domain.errores.AutenticacionException
import com.example.silomonitor.domain.errores.ReglaNegocioException
import com.example.silomonitor.domain.errores.ServidorRechazoException
import com.example.silomonitor.domain.errores.SiloMonitorException
import com.example.silomonitor.domain.movimientos.ReglaCarga
import com.example.silomonitor.domain.movimientos.ReglaConsumo
import com.example.silomonitor.domain.movimientos.ReglaDescarga
import com.example.silomonitor.domain.movimientos.ReglaMovimiento
import com.example.silomonitor.domain.movimientos.ReglaSalida
import com.example.silomonitor.model.TipoMovimiento
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldStartWith
import io.kotest.matchers.types.shouldBeInstanceOf

/** POO: herencia (Regla → ReglaSalida → Descarga/Consumo) y polimorfismo (misma llamada, distinto comportamiento). */
class ReglaMovimientoTest : FunSpec({

    test("cada tipo de movimiento entrega su propia subclase") {
        ReglaMovimiento.para(TipoMovimiento.CARGA) shouldBe ReglaCarga
        ReglaMovimiento.para(TipoMovimiento.DESCARGA) shouldBe ReglaDescarga
        ReglaMovimiento.para(TipoMovimiento.CONSUMO) shouldBe ReglaConsumo
    }

    test("herencia: descarga y consumo son salidas; la carga no") {
        ReglaDescarga.shouldBeInstanceOf<ReglaSalida>()
        ReglaConsumo.shouldBeInstanceOf<ReglaSalida>()
        (ReglaCarga is ReglaSalida) shouldBe false
    }

    test("polimorfismo: la misma llamada aplicar() suma o resta según la subclase") {
        val reglas: List<ReglaMovimiento> = TipoMovimiento.entries.map(ReglaMovimiento::para)
        reglas.map { it.aplicar(nivelActualKg = 1_000.0, cantidadKg = 200.0) } shouldBe listOf(1_200.0, 800.0, 800.0)
    }

    test("polimorfismo: cada regla calcula su máximo y su mensaje") {
        // Silo de 10.000 kg con 9.000 kg: queda 1.000 de capacidad libre y 9.000 disponibles
        ReglaCarga.validar(1_500.0, 9_000.0, 10_000.0)!! shouldStartWith "Supera la capacidad libre"
        ReglaConsumo.validar(1_500.0, 9_000.0, 10_000.0).shouldBeNull()
        ReglaDescarga.validar(9_500.0, 9_000.0, 10_000.0)!! shouldStartWith "Supera el alimento disponible"
        ReglaCarga.validar(0.0, 0.0, 10_000.0) shouldBe "La cantidad debe ser mayor a 0"
    }

    test("solo la descarga sobrescribe exigeObservacion") {
        TipoMovimiento.entries.filter { ReglaMovimiento.para(it).exigeObservacion } shouldBe listOf(TipoMovimiento.DESCARGA)
    }

    test("verificar() lanza una excepción de negocio con un mensaje claro") {
        val error = shouldThrow<ReglaNegocioException> { ReglaConsumo.verificar(5_000.0, 1_000.0, 10_000.0) }
        error.message!! shouldStartWith "Supera el alimento disponible"
        ReglaCarga.verificar(500.0, 1_000.0, 10_000.0) // válido: no lanza nada
    }

    test("las excepciones propias heredan de SiloMonitorException y cada una tiene su título") {
        val errores: List<SiloMonitorException> = listOf(
            ReglaNegocioException("a"),
            ServidorRechazoException("b", 422),
            AutenticacionException("c")
        )
        errores.map { it.titulo } shouldBe listOf("Regla de negocio", "El servidor rechazó la operación (422)", "Autenticación")
    }
})
