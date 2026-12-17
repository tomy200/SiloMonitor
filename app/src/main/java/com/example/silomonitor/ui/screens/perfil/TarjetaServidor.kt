package com.example.silomonitor.ui.screens.perfil

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.silomonitor.model.EstadoSilo
import com.example.silomonitor.ui.components.TituloSeccion
import com.example.silomonitor.ui.theme.colores
import com.example.silomonitor.viewmodel.ServidorViewModel

/** Sección del perfil para conectar la app con el microservicio silos-service. */
@Composable
fun TarjetaServidor(
    onGuardado: (String) -> Unit,
    viewModel: ServidorViewModel = viewModel(factory = ServidorViewModel.Factory)
) {
    val estado by viewModel.estado.collectAsState()
    val foco = LocalFocusManager.current

    ElevatedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TituloSeccion("Servidor (microservicios)")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Dns, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("Usar microservicios", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        if (estado.usarServidor) "Silos, movimientos, login y registro van a los servidores Spring Boot"
                        else "Se usa la API simulada y los usuarios guardados en el teléfono",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = estado.usarServidor, onCheckedChange = viewModel::cambiarUsarServidor)
            }

            OutlinedTextField(
                value = estado.urlEditada,
                onValueChange = viewModel::onUrlChange,
                label = { Text("silos-service") },
                leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                isError = estado.errorUrl != null,
                supportingText = {
                    Text(estado.errorUrl ?: "Celular por cable o emulador: http://localhost:8080/ (con adb reverse)")
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = estado.urlUsuariosEditada,
                onValueChange = viewModel::onUrlUsuariosChange,
                label = { Text("usuarios-service") },
                leadingIcon = { Icon(Icons.Filled.Link, contentDescription = null) },
                isError = estado.errorUrlUsuarios != null,
                supportingText = {
                    Text(estado.errorUrlUsuarios ?: "Login y registro: http://localhost:8081/")
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    foco.clearFocus()
                    if (viewModel.guardarUrl()) onGuardado("Direcciones de los microservicios guardadas")
                }),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = viewModel::probarConexion,
                    enabled = !estado.probando,
                    modifier = Modifier.weight(1f)
                ) {
                    if (estado.probando) {
                        CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Probar conexión")
                    }
                }
                Button(
                    onClick = {
                        foco.clearFocus()
                        if (viewModel.guardarUrl()) onGuardado("Direcciones de los microservicios guardadas")
                    },
                    enabled = estado.hayCambios,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Guardar")
                }
            }

            estado.mensajePrueba?.let { ResultadoPrueba(ok = estado.conexionOk == true, mensaje = it) }
            estado.mensajePruebaUsuarios?.let { ResultadoPrueba(ok = estado.conexionUsuariosOk == true, mensaje = it) }
        }
    }
}

/** Una línea con el resultado de "Probar conexión" de un microservicio. */
@Composable
private fun ResultadoPrueba(ok: Boolean, mensaje: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (ok) Icons.Filled.CheckCircle else Icons.Filled.Error,
            contentDescription = if (ok) "Conectado" else "Error de conexión",
            tint = if (ok) EstadoSilo.NORMAL.colores().principal else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(mensaje, style = MaterialTheme.typography.bodyMedium)
    }
}
