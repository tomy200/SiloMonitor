package com.example.silomonitor.servidor

import com.example.silomonitor.domain.validation.Validadores
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe

/** Validaciones del formulario "Administrar silos". */
class ValidadoresAdministrarTest : StringSpec({

    "el código del silo es letra-guion-dos dígitos y no se repite" {
        Validadores.validarCodigoSilo("p-05", emptyList()).shouldBeNull()
        Validadores.validarCodigoSilo("", emptyList()) shouldBe "Ingresa el código del silo"
        Validadores.validarCodigoSilo("P5", emptyList()) shouldBe "Usa una letra, guion y dos dígitos. Ejemplo: P-05"
        Validadores.validarCodigoSilo("P-01", listOf("P-01")) shouldBe "Ya existe un silo con ese código"
    }

    "granja, nombre y tipo de alimento" {
        Validadores.validarGranja(null) shouldBe "Selecciona la granja"
        Validadores.validarGranja(1).shouldBeNull()
        Validadores.validarNombreSilo("ab") shouldBe "Debe tener al menos 3 caracteres"
        Validadores.validarNombreSilo("x".repeat(41)) shouldBe "Máximo 40 caracteres"
        Validadores.validarNombreSilo("Silo norte").shouldBeNull()
        Validadores.validarTipoAlimento("") shouldBe "Ingresa el tipo de alimento"
        Validadores.validarTipoAlimento("ab") shouldBe "Debe tener al menos 3 caracteres"
        Validadores.validarTipoAlimento("x".repeat(61)) shouldBe "Máximo 60 caracteres"
        Validadores.validarTipoAlimento("Inicio").shouldBeNull()
    }

    "capacidad, nivel inicial y consumo diario" {
        Validadores.aNumero("12,5") shouldBe 12.5
        Validadores.aNumero("12.345").shouldBeNull()
        Validadores.validarCapacidad("") shouldBe "Ingresa la capacidad en kilos"
        Validadores.validarCapacidad("0") shouldBe "La capacidad debe ser mayor a 0"
        Validadores.validarCapacidad("300000") shouldBe "La capacidad máxima es 200.000 kg"
        Validadores.validarCapacidad("10000").shouldBeNull()
        Validadores.validarNivelInicial("", "100") shouldBe "Ingresa el nivel inicial en kilos"
        Validadores.validarNivelInicial("x", "100") shouldBe "Ingresa solo números (máximo 2 decimales)"
        Validadores.validarNivelInicial("200", "100") shouldBe "No puede superar la capacidad del silo"
        Validadores.validarNivelInicial("50", "100").shouldBeNull()
        Validadores.validarConsumoDiario("", "100") shouldBe "Ingresa el consumo diario en kilos"
        Validadores.validarConsumoDiario("x", "100") shouldBe "Ingresa solo números (máximo 2 decimales)"
        Validadores.validarConsumoDiario("200", "100") shouldBe "No puede superar la capacidad del silo"
        Validadores.validarConsumoDiario("20", "100").shouldBeNull()
    }
})
