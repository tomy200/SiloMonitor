package com.example.silomonitor.soporte

import io.kotest.core.spec.style.FunSpec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain

/**
 * Reemplaza Dispatchers.Main (el que usa viewModelScope) por un despachador de prueba con tiempo virtual:
 * avanzar() ejecuta todo lo pendiente, incluso los delay(), sin esperar en tiempo real.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class Corrutinas {
    val dispatcher = StandardTestDispatcher()
    private val scope = CoroutineScope(dispatcher)

    fun avanzar() = dispatcher.scheduler.advanceUntilIdle()

    /** Empieza a escuchar un Flow (estado o eventos) y devuelve la lista de lo que va emitiendo. */
    fun <T> recolectar(flow: Flow<T>): List<T> {
        val valores = mutableListOf<T>()
        scope.launch { flow.collect { valores += it } }
        avanzar()
        return valores
    }

    fun iniciar() = Dispatchers.setMain(dispatcher)

    fun terminar() {
        scope.coroutineContext.cancelChildren()
        Dispatchers.resetMain()
    }
}

/** Instala el despachador de prueba antes de cada prueba del spec y lo quita después. */
fun FunSpec.usarCorrutinasDePrueba(): Corrutinas {
    val corrutinas = Corrutinas()
    beforeTest { corrutinas.iniciar() }
    afterTest { corrutinas.terminar() }
    return corrutinas
}
