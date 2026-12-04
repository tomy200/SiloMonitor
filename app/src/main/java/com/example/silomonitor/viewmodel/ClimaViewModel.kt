package com.example.silomonitor.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.silomonitor.SiloMonitorApp
import com.example.silomonitor.model.ClimaUiState
import com.example.silomonitor.repository.ClimaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Clima de la granja (API externa). Recibe el repositorio por constructor
 * para poder probarlo con un repositorio simulado (MockK).
 */
class ClimaViewModel(private val repositorio: ClimaRepository) : ViewModel() {

    private val _estado = MutableStateFlow<ClimaUiState>(ClimaUiState.Cargando)
    val estado: StateFlow<ClimaUiState> = _estado.asStateFlow()

    private var granjaActual: Int? = null

    /** Carga el clima una sola vez por granja (al rotar la pantalla no se vuelve a pedir). */
    fun cargar(granjaId: Int) {
        if (granjaActual == granjaId && _estado.value is ClimaUiState.Exito) return
        granjaActual = granjaId
        consultar(granjaId)
    }

    fun reintentar() {
        granjaActual?.let(::consultar)
    }

    private fun consultar(granjaId: Int) {
        viewModelScope.launch {
            _estado.value = ClimaUiState.Cargando
            _estado.value = repositorio.obtenerClima(granjaId).fold(
                onSuccess = { ClimaUiState.Exito(it) },
                onFailure = { ClimaUiState.Error(it.message ?: "No se pudo obtener el clima") }
            )
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SiloMonitorApp
                ClimaViewModel(app.contenedor.climaRepository)
            }
        }
    }
}
