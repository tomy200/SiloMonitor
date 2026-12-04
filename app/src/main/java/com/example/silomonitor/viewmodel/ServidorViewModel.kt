package com.example.silomonitor.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.silomonitor.SiloMonitorApp
import com.example.silomonitor.data.preferences.PreferenciasDataStore
import com.example.silomonitor.data.remote.MonitoreoRemoto
import com.example.silomonitor.domain.validation.Validadores
import com.example.silomonitor.model.ServidorUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Configuración de la conexión con el microservicio silos-service:
 * activar/desactivar, dirección del servidor (validada) y "Probar conexión".
 */
class ServidorViewModel(
    private val preferencias: PreferenciasDataStore,
    private val remoto: MonitoreoRemoto
) : ViewModel() {

    private val _estado = MutableStateFlow(ServidorUiState())
    val estado: StateFlow<ServidorUiState> = _estado.asStateFlow()

    private var campoEditado = false

    init {
        viewModelScope.launch {
            combine(preferencias.usarServidor, preferencias.urlServidor) { usar, url -> usar to url }
                .collect { (usar, url) ->
                    _estado.update {
                        it.copy(
                            usarServidor = usar,
                            urlGuardada = url,
                            // Mientras el usuario escribe no se le pisa el texto
                            urlEditada = if (campoEditado) it.urlEditada else url
                        )
                    }
                }
        }
    }

    fun onUrlChange(valor: String) {
        campoEditado = true
        _estado.update { it.copy(urlEditada = valor, errorUrl = null, conexionOk = null, mensajePrueba = null) }
    }

    fun cambiarUsarServidor(valor: Boolean) {
        viewModelScope.launch { preferencias.guardarUsarServidor(valor) }
    }

    /** Valida y guarda la dirección. Devuelve false si no es válida. */
    fun guardarUrl(): Boolean {
        val error = Validadores.validarUrlServidor(_estado.value.urlEditada)
        if (error != null) {
            _estado.update { it.copy(errorUrl = error) }
            return false
        }
        val url = Validadores.normalizarUrl(_estado.value.urlEditada)
        campoEditado = false
        _estado.update { it.copy(urlEditada = url, urlGuardada = url, errorUrl = null) }
        viewModelScope.launch { preferencias.guardarUrlServidor(url) }
        return true
    }

    /** GET /api/estado al microservicio con la dirección escrita (sin necesidad de guardarla antes). */
    fun probarConexion() {
        val actual = _estado.value
        if (actual.probando) return
        val error = Validadores.validarUrlServidor(actual.urlEditada)
        if (error != null) {
            _estado.update { it.copy(errorUrl = error) }
            return
        }
        val url = Validadores.normalizarUrl(actual.urlEditada)
        viewModelScope.launch {
            _estado.update { it.copy(probando = true, conexionOk = null, mensajePrueba = null) }
            remoto.probarConexion(url).fold(
                onSuccess = { servicio ->
                    _estado.update {
                        it.copy(
                            probando = false,
                            conexionOk = true,
                            mensajePrueba = "Conectado a ${servicio.servicio} ${servicio.version} · ${servicio.silos} silos"
                        )
                    }
                },
                onFailure = { e ->
                    _estado.update {
                        it.copy(
                            probando = false,
                            conexionOk = false,
                            mensajePrueba = e.message ?: "No se pudo conectar con el servidor"
                        )
                    }
                }
            )
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SiloMonitorApp
                ServidorViewModel(app.contenedor.preferencias, app.contenedor.monitoreoRemoto)
            }
        }
    }
}
