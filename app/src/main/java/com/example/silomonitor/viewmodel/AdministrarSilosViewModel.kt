package com.example.silomonitor.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.silomonitor.SiloMonitorApp
import com.example.silomonitor.domain.validation.Validadores
import com.example.silomonitor.model.AdministrarSilosUiState
import com.example.silomonitor.model.DatosSilo
import com.example.silomonitor.model.FormularioSilo
import com.example.silomonitor.model.FormularioSiloErrores
import com.example.silomonitor.model.SiloAdmin
import com.example.silomonitor.repository.AdminSilosRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * Pantalla "Administrar silos": CRUD completo contra el microservicio.
 * Read = cargar(), Create = guardar() con un formulario nuevo,
 * Update = guardar() con un formulario de edición, Delete = confirmarEliminacion().
 */
class AdministrarSilosViewModel(private val repositorio: AdminSilosRepository) : ViewModel() {

    private val _estado = MutableStateFlow(AdministrarSilosUiState())
    val estado: StateFlow<AdministrarSilosUiState> = _estado.asStateFlow()

    /** Mensajes de una sola vez para el Snackbar. */
    private val _mensajes = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val mensajes: SharedFlow<String> = _mensajes.asSharedFlow()

    init {
        cargar()
    }

    // ---------------------------- Read ----------------------------

    fun cargar() {
        viewModelScope.launch {
            _estado.update { it.copy(cargando = true, error = null) }
            repositorio.cargar().fold(
                onSuccess = { (silos, granjas) ->
                    _estado.update { it.copy(cargando = false, silos = silos, granjas = granjas) }
                },
                onFailure = { e ->
                    _estado.update { it.copy(cargando = false, error = e.message ?: "No se pudo cargar la lista") }
                }
            )
        }
    }

    // ---------------------------- Formulario (Create / Update) ----------------------------

    fun abrirNuevo() {
        _estado.update { it.copy(formulario = FormularioSilo(esNuevo = true, granjaId = it.granjas.firstOrNull()?.id)) }
    }

    fun abrirEdicion(silo: SiloAdmin) {
        _estado.update {
            it.copy(
                formulario = FormularioSilo(
                    esNuevo = false,
                    codigo = silo.id,
                    granjaId = silo.granjaId,
                    nombre = silo.nombre,
                    tipoAlimento = silo.tipoAlimento,
                    capacidad = numero(silo.capacidadKg),
                    nivel = numero(silo.nivelKg),
                    consumo = numero(silo.consumoDiarioKg),
                    nivelActualKg = silo.nivelKg
                )
            )
        }
    }

    fun cerrarFormulario() {
        _estado.update { it.copy(formulario = null) }
    }

    /** Actualiza el formulario y, si ya se intentó guardar, recalcula los errores en vivo. */
    fun editarFormulario(cambio: (FormularioSilo) -> FormularioSilo) {
        _estado.update { actual ->
            val formulario = actual.formulario ?: return@update actual
            val nuevo = cambio(formulario).copy(errorGeneral = null)
            val conErrores = if (formulario.errores.tieneErrores) nuevo.copy(errores = validar(nuevo)) else nuevo
            actual.copy(formulario = conErrores)
        }
    }

    fun validar(formulario: FormularioSilo): FormularioSiloErrores {
        val existentes = _estado.value.silos.map { it.id }
        return FormularioSiloErrores(
            codigo = if (formulario.esNuevo) Validadores.validarCodigoSilo(formulario.codigo, existentes) else null,
            granja = Validadores.validarGranja(formulario.granjaId),
            nombre = Validadores.validarNombreSilo(formulario.nombre),
            tipoAlimento = Validadores.validarTipoAlimento(formulario.tipoAlimento),
            capacidad = Validadores.validarCapacidad(
                formulario.capacidad,
                if (formulario.esNuevo) 0.0 else formulario.nivelActualKg
            ),
            nivel = if (formulario.esNuevo) Validadores.validarNivelInicial(formulario.nivel, formulario.capacidad) else null,
            consumo = Validadores.validarConsumoDiario(formulario.consumo, formulario.capacidad)
        )
    }

    fun guardar() {
        val formulario = _estado.value.formulario ?: return
        if (formulario.guardando) return
        val errores = validar(formulario)
        if (errores.tieneErrores) {
            _estado.update { it.copy(formulario = formulario.copy(errores = errores)) }
            return
        }
        val datos = DatosSilo(
            id = formulario.codigo.trim().uppercase(),
            granjaId = formulario.granjaId ?: return,
            nombre = formulario.nombre.trim(),
            tipoAlimento = formulario.tipoAlimento.trim(),
            capacidadKg = Validadores.aNumero(formulario.capacidad) ?: return,
            nivelKg = if (formulario.esNuevo) Validadores.aNumero(formulario.nivel) ?: return else formulario.nivelActualKg,
            consumoDiarioKg = Validadores.aNumero(formulario.consumo) ?: return
        )
        viewModelScope.launch {
            _estado.update { it.copy(formulario = formulario.copy(guardando = true, errores = errores)) }
            val resultado = if (formulario.esNuevo) repositorio.crear(datos) else repositorio.actualizar(datos)
            resultado.fold(
                onSuccess = { silo ->
                    _estado.update { actual ->
                        val lista = if (formulario.esNuevo) actual.silos + silo
                        else actual.silos.map { if (it.id == silo.id) silo else it }
                        actual.copy(silos = lista.sortedBy { it.id }, formulario = null)
                    }
                    _mensajes.emit(if (formulario.esNuevo) "Silo ${silo.id} creado en el servidor" else "Silo ${silo.id} actualizado")
                },
                onFailure = { e ->
                    _estado.update {
                        it.copy(
                            formulario = formulario.copy(
                                guardando = false,
                                errores = errores,
                                errorGeneral = e.message ?: "No se pudo guardar"
                            )
                        )
                    }
                }
            )
        }
    }

    // ---------------------------- Delete ----------------------------

    fun pedirEliminar(silo: SiloAdmin) {
        _estado.update { it.copy(siloAEliminar = silo) }
    }

    fun cancelarEliminar() {
        _estado.update { it.copy(siloAEliminar = null) }
    }

    fun confirmarEliminacion() {
        val silo = _estado.value.siloAEliminar ?: return
        if (_estado.value.eliminando) return
        viewModelScope.launch {
            _estado.update { it.copy(eliminando = true) }
            repositorio.eliminar(silo.id).fold(
                onSuccess = {
                    _estado.update { actual ->
                        actual.copy(
                            silos = actual.silos.filterNot { it.id == silo.id },
                            siloAEliminar = null,
                            eliminando = false
                        )
                    }
                    _mensajes.emit("Silo ${silo.id} eliminado")
                },
                onFailure = { e ->
                    _estado.update { it.copy(siloAEliminar = null, eliminando = false) }
                    _mensajes.emit(e.message ?: "No se pudo eliminar el silo")
                }
            )
        }
    }

    companion object {
        /** 12000.0 → "12000"; 12.5 → "12.5" (para mostrar en los campos del formulario). */
        fun numero(valor: Double): String =
            if (valor % 1.0 == 0.0) valor.toLong().toString() else String.format(Locale.US, "%.2f", valor).trimEnd('0')

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as SiloMonitorApp
                AdministrarSilosViewModel(app.contenedor.adminSilosRepository)
            }
        }
    }
}
