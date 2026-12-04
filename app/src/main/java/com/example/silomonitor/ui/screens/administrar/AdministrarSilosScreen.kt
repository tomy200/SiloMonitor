package com.example.silomonitor.ui.screens.administrar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.silomonitor.model.FormularioSilo
import com.example.silomonitor.model.GranjaOpcion
import com.example.silomonitor.model.SiloAdmin
import com.example.silomonitor.ui.components.BarraNivel
import com.example.silomonitor.ui.components.CampoFormulario
import com.example.silomonitor.ui.components.EstadoChip
import com.example.silomonitor.ui.components.EstadoVacio
import com.example.silomonitor.ui.components.MensajeError
import com.example.silomonitor.util.Formatos
import com.example.silomonitor.viewmodel.AdministrarSilosViewModel

/**
 * Administrar silos (solo supervisores): CRUD completo contra el microservicio silos-service.
 * Lista (GET), crear (POST), editar (PUT) y eliminar (DELETE).
 */
@Composable
fun AdministrarSilosScreen(
    snackbarHostState: SnackbarHostState,
    viewModel: AdministrarSilosViewModel = viewModel(factory = AdministrarSilosViewModel.Factory)
) {
    val estado by viewModel.estado.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.mensajes.collect { snackbarHostState.showSnackbar(it) }
    }

    Box(Modifier.fillMaxSize()) {
        when {
            estado.cargando && estado.silos.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            estado.error != null && estado.silos.isEmpty() -> Column(
                Modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                MensajeError(estado.error)
                Spacer(Modifier.size(12.dp))
                OutlinedButton(onClick = viewModel::cargar) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Reintentar")
                }
            }
            estado.silos.isEmpty() -> EstadoVacio(
                icono = Icons.Filled.Inventory,
                titulo = "No hay silos en el servidor",
                descripcion = "Agrega el primero con el botón \"Nuevo silo\""
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.testTag("lista_admin_silos")
            ) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${estado.silos.size} silos en el microservicio",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = viewModel::cargar, enabled = !estado.cargando) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Actualizar desde el servidor")
                        }
                    }
                }
                items(estado.silos, key = { it.id }) { silo ->
                    TarjetaSiloAdmin(
                        silo = silo,
                        onEditar = { viewModel.abrirEdicion(silo) },
                        onEliminar = { viewModel.pedirEliminar(silo) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = estado.granjas.isNotEmpty(),
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp)
        ) {
            ExtendedFloatingActionButton(
                onClick = viewModel::abrirNuevo,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text("Nuevo silo") }
            )
        }
    }

    estado.formulario?.let { formulario ->
        DialogoFormularioSilo(
            formulario = formulario,
            granjas = estado.granjas,
            onCambio = viewModel::editarFormulario,
            onGuardar = viewModel::guardar,
            onCerrar = viewModel::cerrarFormulario
        )
    }

    estado.siloAEliminar?.let { silo ->
        AlertDialog(
            onDismissRequest = viewModel::cancelarEliminar,
            icon = { Icon(Icons.Filled.Delete, contentDescription = null) },
            title = { Text("¿Eliminar ${silo.nombre}?") },
            text = {
                Text("Se eliminará del servidor junto con sus movimientos y alertas. Esta acción no se puede deshacer.")
            },
            confirmButton = {
                Button(onClick = viewModel::confirmarEliminacion, enabled = !estado.eliminando) {
                    Text(if (estado.eliminando) "Eliminando…" else "Eliminar")
                }
            },
            dismissButton = { TextButton(onClick = viewModel::cancelarEliminar) { Text("Cancelar") } }
        )
    }
}

@Composable
private fun TarjetaSiloAdmin(
    silo: SiloAdmin,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("${silo.id} · ${silo.nombre}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "${silo.granjaNombre} · ${silo.tipoAlimento}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onEditar) { Icon(Icons.Filled.Edit, contentDescription = "Editar ${silo.id}") }
                IconButton(onClick = onEliminar) {
                    Icon(Icons.Filled.Delete, contentDescription = "Eliminar ${silo.id}", tint = MaterialTheme.colorScheme.error)
                }
            }
            BarraNivel(porcentaje = silo.porcentaje, estado = silo.estado)
            Row(verticalAlignment = Alignment.CenterVertically) {
                EstadoChip(silo.estado)
                Spacer(Modifier.width(12.dp))
                Text(
                    "${Formatos.kg(silo.nivelKg)} de ${Formatos.kg(silo.capacidadKg)} · consumo ${Formatos.kg(silo.consumoDiarioKg)}/día",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
private fun DialogoFormularioSilo(
    formulario: FormularioSilo,
    granjas: List<GranjaOpcion>,
    onCambio: ((FormularioSilo) -> FormularioSilo) -> Unit,
    onGuardar: () -> Unit,
    onCerrar: () -> Unit
) {
    val numerico = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    AlertDialog(
        onDismissRequest = { if (!formulario.guardando) onCerrar() },
        title = { Text(if (formulario.esNuevo) "Nuevo silo" else "Editar ${formulario.codigo}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (formulario.esNuevo) {
                    CampoFormulario(
                        valor = formulario.codigo,
                        onValorChange = { v -> onCambio { it.copy(codigo = v.uppercase()) } },
                        etiqueta = "Código",
                        error = formulario.errores.codigo,
                        textoAyuda = "Ejemplo: P-05",
                        iconoInicio = Icons.Filled.Tag,
                        maxLength = 4
                    )
                    Text("Granja", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        granjas.forEach { granja ->
                            FilterChip(
                                selected = formulario.granjaId == granja.id,
                                onClick = { onCambio { it.copy(granjaId = granja.id) } },
                                label = { Text(granja.nombre.removePrefix("Granja ")) }
                            )
                        }
                    }
                    formulario.errores.granja?.let { MensajeError(it) }
                }
                CampoFormulario(
                    valor = formulario.nombre,
                    onValorChange = { v -> onCambio { it.copy(nombre = v) } },
                    etiqueta = "Nombre",
                    error = formulario.errores.nombre,
                    maxLength = 40
                )
                CampoFormulario(
                    valor = formulario.tipoAlimento,
                    onValorChange = { v -> onCambio { it.copy(tipoAlimento = v) } },
                    etiqueta = "Tipo de alimento",
                    error = formulario.errores.tipoAlimento,
                    maxLength = 60
                )
                CampoFormulario(
                    valor = formulario.capacidad,
                    onValorChange = { v -> onCambio { it.copy(capacidad = v) } },
                    etiqueta = "Capacidad",
                    error = formulario.errores.capacidad,
                    iconoInicio = Icons.Filled.Scale,
                    sufijo = "kg",
                    keyboardOptions = numerico
                )
                if (formulario.esNuevo) {
                    CampoFormulario(
                        valor = formulario.nivel,
                        onValorChange = { v -> onCambio { it.copy(nivel = v) } },
                        etiqueta = "Nivel inicial",
                        error = formulario.errores.nivel,
                        sufijo = "kg",
                        keyboardOptions = numerico
                    )
                }
                CampoFormulario(
                    valor = formulario.consumo,
                    onValorChange = { v -> onCambio { it.copy(consumo = v) } },
                    etiqueta = "Consumo diario",
                    error = formulario.errores.consumo,
                    sufijo = "kg/día",
                    keyboardOptions = numerico
                )
                if (!formulario.esNuevo) {
                    Text(
                        "El nivel actual (${Formatos.kg(formulario.nivelActualKg)}) cambia solo con cargas, descargas y consumos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                MensajeError(formulario.errorGeneral)
            }
        },
        confirmButton = {
            Button(onClick = onGuardar, enabled = !formulario.guardando) {
                if (formulario.guardando) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(if (formulario.esNuevo) "Crear" else "Guardar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onCerrar, enabled = !formulario.guardando) { Text("Cancelar") }
        }
    )
}
