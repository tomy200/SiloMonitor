package com.example.silomonitor.servidor

import com.example.silomonitor.domain.CalculosClima
import com.example.silomonitor.domain.validation.Validadores
import io.kotest.core.spec.style.StringSpec
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain

/** Reglas puras (sin Android): validación de la URL del servidor y recomendaciones del clima. */
class ValidadoresServidorTest : StringSpec({

    "acepta localhost y el emulador por HTTP" {
        Validadores.validarUrlServidor("http://localhost:8080/").shouldBeNull()
        Validadores.validarUrlServidor("http://10.0.2.2:8080").shouldBeNull()
    }

    "acepta cualquier servidor por HTTPS" {
        Validadores.validarUrlServidor("https://silos.miempresa.cl/").shouldBeNull()
    }

    "rechaza HTTP hacia otros servidores por seguridad" {
        Validadores.validarUrlServidor("http://192.168.1.20:8080/")!! shouldContain "HTTP solo se permite"
    }

    "rechaza direcciones vacías, sin protocolo o con puerto inválido" {
        Validadores.validarUrlServidor("   ") shouldBe "Ingresa la dirección del servidor"
        Validadores.validarUrlServidor("localhost:8080").shouldNotBeNull()
        Validadores.validarUrlServidor("http://localhost:99999/") shouldBe "El puerto debe estar entre 1 y 65535"
    }

    "agrega la barra final que exige Retrofit" {
        Validadores.normalizarUrl(" http://localhost:8080 ") shouldBe "http://localhost:8080/"
        Validadores.normalizarUrl("http://localhost:8080/") shouldBe "http://localhost:8080/"
    }

    "la lluvia tiene prioridad en la recomendación del clima" {
        CalculosClima.recomendacion(32.0, 95, 2.0)!! shouldContain "lloviendo"
    }

    "con clima templado y seco no hay recomendación" {
        CalculosClima.recomendacion(20.0, 50, 0.0).shouldBeNull()
    }

    "traduce los códigos de clima de Open-Meteo" {
        CalculosClima.descripcion(0) shouldBe "Despejado"
        CalculosClima.descripcion(63) shouldBe "Lluvia"
        CalculosClima.descripcion(1234) shouldBe "Sin información"
    }
})
