package com.example.silomonitor.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.silomonitor.SiloMonitorApp
import com.example.silomonitor.data.preferences.PreferenciasDataStore
import com.example.silomonitor.data.remote.MonitoreoRemoto
import com.example.silomonitor.data.remote.UsuariosRemoto
import com.example.silomonitor.domain.validation.Validadores
import com.example.silomonitor.model.ServidorUiState
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Configuración de la conexión con los microservicios:
 * activar/desactivar, dirección de silos-service y de usuarios-service (validadas) y "Probar conexión".
 */
class ServidorViewModel(
    private val preferencias: PreferenciasDataStore,
    private val remoto: MonitoreoRemoto,
    private val usuariosRemoto: UsuariosRemoto
) : ViewModel() {

    private val _estado = MutableStateFlow(ServidorUiState())
    val estado: StateFlow<ServidorUiState> = _estado.asStateFlow()

    private var campoEditado = false

    init {
        viewModelScope.launch {
            combine(preferencias.usarServidor, preferencias.urlServidor, preferencias.urlUsuarios) { usar, url, urlUsuarios ->
                Triple(usar, url, urlUsuarios)
            }.collect { (usar, url, urlUsuarios) ->
                _estado.update {
                    it.copy(
                        usarServidor = usar,
                        urlGuardada = url,
                        urlUsuariosGuardada = urlUsuarios,
                        // Mientras el usuario escribe no se le pisa el texto
                        urlEditada = if (campoEditado) it.urlEditada else url,
                        urlUsuariosEditada = if (campoEditado) it.urlUsuariosEditada else urlUsuarios
                    )
                }
            }
        }
    }

    fun onUrlChange(valor: String) {
        campoEditado = true
        _estado.update { it.copy(urlEditada = valor, errorUrl = null, conexionOk = null, mensajePrueba = null) }
    }

    fun onUrlUsuariosChange(valor: String) {
        campoEditado = true
        _estado.update {
            it.copy(urlUsuariosEditada = valor, errorUrlUsuarios = null, conexionUsuariosOk = null, mensajePruebaUsuarios = null)
        }
    }

    fun cambiarUsarServidor(valor: Boolean) {
        viewModelScope.launch { preferencias.guardarUsarServidor(valor) }
    }

    /** Valida los dos campos. Devuelve true si ambos son válidos. */
    private fun validarCampos(): Boolean {
        val actual = _estado.value
        val error = Validadores.validarUrlServidor(actual.urlEditada)
        val errorUsuarios = Validadores.validarUrlServidor(actual.urlUsuariosEditada)
        _estado.update { it.copy(errorUrl = error, errorUrlUsuarios = errorUsuarios) }
        return error == null && errorUsuarios == null
    }

    /** Valida y guarda las dos direcciones. Devuelve false si alguna no es válida. */
    fun guardarUrl(): Boolean {
        if (!validarCampos()) return false
        val url = Validadores.normalizarUrl(_estado.value.urlEditada)
        val urlUsuarios = Validadores.normalizarUrl(_estado.value.urlUsuariosEditada)
        campoEditado = false
        _estado.update {
            it.copy(urlEditada = url, urlGuardada = url, urlUsuariosEditada = urlUsuarios, urlUsuariosGuardada = urlUsuarios)
        }
        viewModelScope.launch {
            preferencias.guardarUrlServidor(url)
            preferencias.guardarUrlUsuarios(urlUsuarios)
        }
        return true
    }

    /** GET /api/estado a los dos microservicios a la vez, con las direcciones escritas (sin necesidad de guardarlas). */
    fun probarConexion() {
        if (_estado.value.probando || !validarCampos()) return
        val url = Validadores.normalizarUrl(_estado.value.urlEditada)
        val urlUsuarios = Validadores.normalizarUrl(_estado.value.urlUsuariosEditada)
        viewModelScope.launch {
            _estado.update {
                it.copy(probando = true, conexionOk = null, mensajePrueba = null, conexionUsuariosOk = null, mensajePruebaUsuarios = null)
            }
            val silos = async { remoto.probarConexion(url) }
            val usuarios = async { usuariosRemoto.probarConexion(urlUsuarios) }
            val resultadoSilos = silos.await()
            val resultadoUsuarios = usuarios.await()
            _estado.update {
                it.copy(
                    probando = false,
                    conexionOk = resultadoSilos.isSuccess,
                    mensajePrueba = resultadoSilos.fold(
                        onSuccess = { s -> "Conectado a ${s.servicio} ${s.version} · ${s.silos} silos" },
                        onFailure = { e -> e.message ?: "No se pudo conectar con silos-service" }
                    ),
                    conexionUsuariosOk = resultadoUsuarios.isSuccess,
                    mensajePruebaUsuarios = resultadoUsuarios.fold(
                        onSuccess = { s -> "Conectado a ${s.servicio} ${s.version} · ${s.usuarios} usuarios" },
                        onFailure = { e -> e.message ?: "No se pudo conectar con usuarios-service" }
                    )
                )
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SiloMonitorApp
                ServidorViewModel(app.contenedor.preferencias, app.contenedor.monitoreoRemoto, app.contenedor.usuariosRemoto)
            }
        }
    }
}
