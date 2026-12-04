package com.example.silomonitor.repository

import com.example.silomonitor.data.local.dao.GranjaDao
import com.example.silomonitor.data.local.dao.SiloDao
import com.example.silomonitor.data.local.entity.GranjaEntity
import com.example.silomonitor.data.local.entity.SiloEntity
import com.example.silomonitor.data.preferences.PreferenciasDataStore
import com.example.silomonitor.data.remote.MonitoreoRemoto
import com.example.silomonitor.data.remote.dto.SiloCrearDto
import com.example.silomonitor.data.remote.dto.SiloEditarDto
import com.example.silomonitor.data.remote.dto.SiloRemotoDto
import com.example.silomonitor.domain.CalculosSilo
import com.example.silomonitor.model.DatosSilo
import com.example.silomonitor.model.GranjaOpcion
import com.example.silomonitor.model.SiloAdmin
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/**
 * CRUD de silos contra el microservicio silos-service (Create, Read, Update, Delete).
 * Cada cambio confirmado por el servidor se copia en Room, para que el resto de la app
 * (resumen, lista, detalle) lo muestre de inmediato y siga disponible sin conexión.
 */
class AdminSilosRepository(
    private val remoto: MonitoreoRemoto,
    private val preferencias: PreferenciasDataStore,
    private val siloDao: SiloDao,
    private val granjaDao: GranjaDao
) {

    /** Read: GET /api/granjas y GET /api/silos. También actualiza el catálogo local. */
    suspend fun cargar(): Result<Pair<List<SiloAdmin>, List<GranjaOpcion>>> = conServidor { url ->
        val granjas = remoto.listarGranjas(url)
        val silos = remoto.listarSilos(url)
        granjaDao.insertarTodas(granjas.map { GranjaEntity(it.id, it.nombre, it.ubicacion) })
        sincronizarCatalogo(silos)
        silos.map(::aModelo) to granjas.map { GranjaOpcion(it.id, it.nombre) }
    }

    /** Create: POST /api/silos */
    suspend fun crear(datos: DatosSilo): Result<SiloAdmin> = conServidor { url ->
        val creado = remoto.crearSilo(
            url,
            SiloCrearDto(
                id = datos.id,
                granjaId = datos.granjaId,
                nombre = datos.nombre,
                tipoAlimento = datos.tipoAlimento,
                capacidadKg = datos.capacidadKg,
                nivelKg = datos.nivelKg,
                consumoDiarioKg = datos.consumoDiarioKg
            )
        )
        siloDao.guardar(aEntidad(creado))
        aModelo(creado)
    }

    /** Update: PUT /api/silos/{id}. El nivel local se mantiene (cambia solo con movimientos). */
    suspend fun actualizar(datos: DatosSilo): Result<SiloAdmin> = conServidor { url ->
        val editado = remoto.actualizarSilo(
            url,
            datos.id,
            SiloEditarDto(datos.nombre, datos.tipoAlimento, datos.capacidadKg, datos.consumoDiarioKg)
        )
        val local = siloDao.obtener(editado.id)
        siloDao.guardar(
            local?.copy(
                nombre = editado.nombre,
                tipoAlimento = editado.tipoAlimento,
                capacidadKg = editado.capacidadKg,
                consumoDiarioKg = editado.consumoDiarioKg
            ) ?: aEntidad(editado)
        )
        aModelo(editado)
    }

    /** Delete: DELETE /api/silos/{id}. En Room se borran también sus movimientos, alertas e incidencias. */
    suspend fun eliminar(siloId: String): Result<Unit> = conServidor { url ->
        remoto.eliminarSilo(url, siloId)
        siloDao.eliminar(siloId)
    }

    /** Agrega los silos nuevos del servidor, actualiza sus datos y quita los que ya no existen. */
    private suspend fun sincronizarCatalogo(remotos: List<SiloRemotoDto>) {
        val locales = siloDao.obtenerTodos().associateBy { it.id }
        remotos.forEach { remoto ->
            val local = locales[remoto.id]
            siloDao.guardar(
                local?.copy(
                    nombre = remoto.nombre,
                    tipoAlimento = remoto.tipoAlimento,
                    capacidadKg = remoto.capacidadKg,
                    consumoDiarioKg = remoto.consumoDiarioKg
                ) ?: aEntidad(remoto)
            )
        }
        val idsRemotos = remotos.map { it.id }.toSet()
        locales.keys.filterNot { it in idsRemotos }.forEach { siloDao.eliminar(it) }
    }

    /** Ejecuta la operación solo si el microservicio está activado en Perfil. */
    private suspend fun <T> conServidor(bloque: suspend (String) -> T): Result<T> {
        if (!preferencias.usarServidor.first()) {
            return Result.failure(IllegalStateException("Activa el microservicio en Perfil → Servidor para administrar silos"))
        }
        return try {
            Result.success(bloque(preferencias.urlServidor.first()))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        fun aModelo(dto: SiloRemotoDto): SiloAdmin {
            val porcentaje = CalculosSilo.porcentaje(dto.nivelKg, dto.capacidadKg)
            return SiloAdmin(
                id = dto.id,
                granjaId = dto.granjaId,
                granjaNombre = dto.granjaNombre,
                nombre = dto.nombre,
                tipoAlimento = dto.tipoAlimento,
                capacidadKg = dto.capacidadKg,
                nivelKg = dto.nivelKg,
                consumoDiarioKg = dto.consumoDiarioKg,
                porcentaje = porcentaje,
                estado = CalculosSilo.estado(porcentaje)
            )
        }

        fun aEntidad(dto: SiloRemotoDto) = SiloEntity(
            id = dto.id,
            granjaId = dto.granjaId,
            nombre = dto.nombre,
            tipoAlimento = dto.tipoAlimento,
            capacidadKg = dto.capacidadKg,
            nivelKg = dto.nivelKg,
            consumoDiarioKg = dto.consumoDiarioKg,
            ultimaActualizacion = dto.ultimaActualizacion
        )
    }
}
