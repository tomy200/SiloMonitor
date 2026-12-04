package com.example.silomonitor.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.silomonitor.model.ClimaGranja
import com.example.silomonitor.model.ClimaUiState
import com.example.silomonitor.ui.theme.SiloMonitorTheme
import java.util.Locale

/**
 * Tarjeta con el clima actual de la granja (API externa Open-Meteo).
 * Es "sin estado": recibe el estado y avisa del reintento, así se puede probar con Compose UI Test.
 */
@Composable
fun ClimaCard(
    estado: ClimaUiState,
    onReintentar: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TituloSeccion("Clima en la granja")
            AnimatedContent(targetState = estado, label = "clima") { actual ->
                when (actual) {
                    ClimaUiState.Cargando -> Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.testTag(TAG_CARGANDO)
                    ) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(12.dp))
                        Text("Consultando el clima…", style = MaterialTheme.typography.bodyMedium)
                    }
                    is ClimaUiState.Error -> Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                actual.mensaje,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.testTag(TAG_ERROR)
                            )
                        }
                        TextButton(onClick = onReintentar) { Text("Reintentar") }
                    }
                    is ClimaUiState.Exito -> DatosClima(actual.clima)
                }
            }
        }
    }
}

@Composable
private fun DatosClima(clima: ClimaGranja) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Thermostat, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Text(
                "${formato(clima.temperaturaC)} °C",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag(TAG_TEMPERATURA)
            )
            Spacer(Modifier.width(12.dp))
            Text(
                "${clima.descripcion} · ${clima.hora}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Dato(Icons.Filled.WaterDrop, "Humedad ${clima.humedadPct} %")
            Dato(Icons.Filled.Air, "Viento ${formato(clima.vientoKmh)} km/h")
        }
        clima.recomendacion?.let { texto ->
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().testTag(TAG_RECOMENDACION)
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Warning, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(texto, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Text(
            "Fuente: Open-Meteo (API externa)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline
        )
    }
}

@Composable
private fun Dato(icono: androidx.compose.ui.graphics.vector.ImageVector, texto: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icono, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.width(4.dp))
        Text(texto, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun formato(valor: Double) = String.format(Locale("es", "CL"), "%.1f", valor)

const val TAG_CARGANDO = "clima_cargando"
const val TAG_ERROR = "clima_error"
const val TAG_TEMPERATURA = "clima_temperatura"
const val TAG_RECOMENDACION = "clima_recomendacion"

@Preview
@Composable
private fun ClimaCardPreview() {
    SiloMonitorTheme {
        ClimaCard(
            estado = ClimaUiState.Exito(
                ClimaGranja(1, 18.4, 85, 0.0, 12.3, "Nublado", "Humedad alta: riesgo de hongos en el alimento.", "14:00")
            ),
            onReintentar = {}
        )
    }
}
