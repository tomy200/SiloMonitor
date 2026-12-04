package com.example.silomonitor.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.silomonitor.model.ClimaGranja
import com.example.silomonitor.model.ClimaUiState
import com.example.silomonitor.ui.components.ClimaCard
import com.example.silomonitor.ui.components.TAG_CARGANDO
import com.example.silomonitor.ui.components.TAG_ERROR
import com.example.silomonitor.ui.components.TAG_RECOMENDACION
import com.example.silomonitor.ui.components.TAG_TEMPERATURA
import com.example.silomonitor.ui.theme.SiloMonitorTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Prueba de interfaz (Compose UI Test) de la tarjeta de clima.
 * Se ejecuta en un emulador o celular: clic derecho en la carpeta androidTest → Run 'Tests'.
 */
@RunWith(AndroidJUnit4::class)
class ClimaCardTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val climaHumedo = ClimaGranja(
        granjaId = 1,
        temperaturaC = 18.4,
        humedadPct = 85,
        precipitacionMm = 0.0,
        vientoKmh = 12.0,
        descripcion = "Nublado",
        recomendacion = "Humedad alta: riesgo de hongos en el alimento. Revisa sellos y ventilación del silo.",
        hora = "14:00"
    )

    @Test
    fun muestraElIndicadorMientrasCarga() {
        composeRule.setContent {
            SiloMonitorTheme { ClimaCard(estado = ClimaUiState.Cargando, onReintentar = {}) }
        }
        composeRule.onNodeWithTag(TAG_CARGANDO).assertIsDisplayed()
        composeRule.onNodeWithText("Consultando el clima…").assertIsDisplayed()
    }

    @Test
    fun muestraTemperaturaHumedadYRecomendacion() {
        composeRule.setContent {
            SiloMonitorTheme { ClimaCard(estado = ClimaUiState.Exito(climaHumedo), onReintentar = {}) }
        }
        composeRule.onNodeWithTag(TAG_TEMPERATURA).assertIsDisplayed()
        composeRule.onNodeWithText("18,4 °C").assertIsDisplayed()
        composeRule.onNodeWithText("Humedad 85 %").assertIsDisplayed()
        composeRule.onNodeWithTag(TAG_RECOMENDACION).assertIsDisplayed()
    }

    @Test
    fun enErrorMuestraElMensajeYPermiteReintentar() {
        var reintentos = 0
        composeRule.setContent {
            SiloMonitorTheme {
                ClimaCard(
                    estado = ClimaUiState.Error("Sin internet: no se pudo consultar el clima"),
                    onReintentar = { reintentos++ }
                )
            }
        }
        composeRule.onNodeWithTag(TAG_ERROR).assertIsDisplayed()
        composeRule.onNodeWithText("Reintentar").performClick()
        assertEquals(1, reintentos)
    }
}
