package com.example.silomonitor.repositorio

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.silomonitor.data.local.SiloDatabase
import com.example.silomonitor.data.preferences.PreferenciasDataStore
import com.example.silomonitor.data.remote.LecturaSiloDto
import com.example.silomonitor.data.remote.MonitoreoRemoto
import com.example.silomonitor.domain.errores.ServidorRechazoException
import com.example.silomonitor.data.remote.SiloApiSimulada
import com.example.silomonitor.model.EstadoSilo
import com.example.silomonitor.model.Prioridad
import com.example.silomonitor.model.TipoIncidencia
import com.example.silomonitor.model.TipoMovimiento
import com.example.silomonitor.repository.SiloRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.IOException

/**
 * Repositorio principal con una base Room REAL en memoria (Robolectric) y la red simulada con MockK.
 * Prueba las reglas de movimientos, alertas, incidencias y la sincronización con el microservicio.
 */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class, sdk = [34])
class SiloRepositoryTest {

    private val url = "http://localhost:8080/"
    private val usarServidor = MutableStateFlow(false)
    private val sinConexion = MutableStateFlow(false)
    private val remoto = mockk<MonitoreoRemoto>()
    private lateinit var db: SiloDatabase
    private lateinit var repositorio: SiloRepository

    @Before
    fun preparar() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, SiloDatabase::class.java).allowMainThreadQueries().build()
        val preferencias = mockk<PreferenciasDataStore>(relaxed = true) {
            every { usarServidor } returns this@SiloRepositoryTest.usarServidor
            every { simularSinConexion } returns sinConexion
            every { urlServidor } returns MutableStateFlow(url)
            every { notificacionesActivas } returns MutableStateFlow(true)
            every { ultimaSincronizacion } returns MutableStateFlow(null)
        }
        repositorio = SiloRepository(context, db, SiloApiSimulada(), remoto, preferencias)
        runBlocking { repositorio.inicializarSiEsNecesario() }
    }

    @After
    fun cerrar() = db.close()

    private fun nivel(id: String) = runBlocking { db.siloDao().obtener(id)!!.nivelKg }

    @Test
    fun cargaLosDatosDeDemostracionUnaSolaVez() = runBlocking {
        repositorio.inicializarSiEsNecesario() // segunda vez: no duplica
        assertEquals(12, repositorio.silos.first().size)
        assertEquals(3, repositorio.granjas.first().size)
        assertTrue(repositorio.alertasActivas.first() > 0)
    }

    @Test
    fun unaCargaLocalSubeElNivelSinUsarElServidor() = runBlocking {
        val antes = nivel("P-04")
        val r = repositorio.registrarMovimiento("P-04", TipoMovimiento.CARGA, 10_000.0, "", "Juan").getOrThrow()

        assertEquals(antes + 10_000.0, nivel("P-04"), 0.01)
        assertEquals(EstadoSilo.NORMAL, r.estadoNuevo)
        assertNull(r.enviadoAlServidor)
        coVerify(exactly = 0) { remoto.enviarMovimiento(any(), any(), any(), any(), any(), any()) }
    }

    @Test
    fun unConsumoQueDejaElSiloCriticoGeneraAlerta() = runBlocking {
        val activasAntes = repositorio.alertasActivas.first()
        // P-03: 25.000 kg al 54 % → consumir 9.000 kg lo deja en 18 %
        val r = repositorio.registrarMovimiento("P-03", TipoMovimiento.CONSUMO, 9_000.0, "", "Juan").getOrThrow()

        assertEquals(EstadoSilo.CRITICO, r.estadoNuevo)
        assertTrue(r.alertaGenerada)
        assertEquals(activasAntes + 1, repositorio.alertasActivas.first())
        assertEquals("CONSUMO", repositorio.movimientos("P-03").first().first().tipo)
    }

    @Test
    fun alReponerUnSiloSusAlertasSeCierranSolas() = runBlocking {
        // P-04 está crítico (15 %) y tiene una alerta activa
        repositorio.registrarMovimiento("P-04", TipoMovimiento.CARGA, 15_000.0, "", "Juan").getOrThrow()

        val delSilo = repositorio.alertas.first().filter { it.alerta.siloId == "P-04" }
        assertTrue(delSilo.all { it.alerta.atendida })
    }

    @Test
    fun noPermiteDejarElSiloFueraDeSuCapacidad() = runBlocking {
        val resultado = repositorio.registrarMovimiento("P-01", TipoMovimiento.CARGA, 999_999.0, "", "Juan")
        assertTrue(resultado.isFailure)
        val inexistente = repositorio.registrarMovimiento("X-99", TipoMovimiento.CARGA, 10.0, "", "Juan")
        assertTrue(inexistente.isFailure)
    }

    @Test
    fun conServidorElMovimientoSeEnviaYQuedaSincronizado() = runBlocking {
        usarServidor.value = true
        coEvery { remoto.enviarMovimiento(url, "P-01", TipoMovimiento.CARGA, 100.0, "", "Juan") } returns mockk()

        val r = repositorio.registrarMovimiento("P-01", TipoMovimiento.CARGA, 100.0, "", "Juan").getOrThrow()

        assertEquals(true, r.enviadoAlServidor)
    }

    @Test
    fun sinConexionElMovimientoSeGuardaSoloEnElTelefono() = runBlocking {
        usarServidor.value = true
        coEvery { remoto.enviarMovimiento(any(), any(), any(), any(), any(), any()) } throws IOException("sin red")
        val antes = nivel("P-01")

        val r = repositorio.registrarMovimiento("P-01", TipoMovimiento.CARGA, 100.0, "", "Juan").getOrThrow()

        assertEquals(false, r.enviadoAlServidor)
        assertEquals(antes + 100.0, nivel("P-01"), 0.01)
    }

    @Test
    fun conLaSimulacionSinConexionTampocoSeEnviaAlServidor() = runBlocking {
        usarServidor.value = true
        sinConexion.value = true

        val r = repositorio.registrarMovimiento("P-01", TipoMovimiento.CARGA, 100.0, "", "Juan").getOrThrow()

        assertEquals(false, r.enviadoAlServidor)
    }

    @Test
    fun siElServidorRechazaElMovimientoNoSeGuarda() = runBlocking {
        usarServidor.value = true
        coEvery { remoto.enviarMovimiento(any(), any(), any(), any(), any(), any()) } throws
            ServidorRechazoException("La cantidad supera el alimento disponible", 422)
        val antes = nivel("P-01")

        val resultado = repositorio.registrarMovimiento("P-01", TipoMovimiento.CONSUMO, 100.0, "", "Juan")

        assertEquals("La cantidad supera el alimento disponible", resultado.exceptionOrNull()?.message)
        assertEquals(antes, nivel("P-01"), 0.01)
    }

    @Test
    fun sincronizarConLaApiSimuladaActualizaLosNiveles() = runBlocking {
        val r = repositorio.sincronizar().getOrThrow()

        assertEquals(12, r.silosActualizados)
        assertFalse(r.desdeServidor)
        assertFalse(repositorio.sincronizando.value)
    }

    @Test
    fun sincronizarSinConexionSimuladaFalla() = runBlocking {
        sinConexion.value = true
        assertTrue(repositorio.sincronizar().isFailure)
        usarServidor.value = true
        assertTrue(repositorio.sincronizar().isFailure)
    }

    @Test
    fun sincronizarConElMicroservicioRegistraConsumosYAlertas() = runBlocking {
        usarServidor.value = true
        // El servidor informa que P-03 bajó a 3.000 kg (12 %) → consumo y alerta crítica
        coEvery { remoto.obtenerLecturas(url) } returns listOf(
            LecturaSiloDto("P-03", 3_000.0, System.currentTimeMillis()),
            LecturaSiloDto("NO-EXISTE", 10.0, System.currentTimeMillis())
        )

        val r = repositorio.sincronizar().getOrThrow()

        assertTrue(r.desdeServidor)
        assertEquals(1, r.alertasNuevas)
        assertEquals(3_000.0, nivel("P-03"), 0.01)
        assertEquals("Lectura automática del sensor", repositorio.movimientos("P-03").first().first().observacion)
    }

    @Test
    fun sincronizarConElServidorApagadoFalla() = runBlocking {
        usarServidor.value = true
        coEvery { remoto.obtenerLecturas(url) } throws IOException("No se pudo conectar con el servidor")

        val resultado = repositorio.sincronizar()

        assertEquals("No se pudo conectar con el servidor", resultado.exceptionOrNull()?.message)
    }

    @Test
    fun guardaIncidenciasYAtiendeAlertas() = runBlocking {
        repositorio.reportarIncidencia("P-01", TipoIncidencia.entries.first(), Prioridad.ALTA, "Tapa del silo dañada", "foto", "Juan")
            .getOrThrow()
        assertEquals(1, repositorio.incidencias("P-01").first().size)

        val alerta = repositorio.alertas.first().first { !it.alerta.atendida }
        repositorio.atenderAlerta(alerta.alerta.id, "Carla")
        val atendida = repositorio.alertas.first().first { it.alerta.id == alerta.alerta.id }
        assertTrue(atendida.alerta.atendida)
    }

    @Test
    fun elDetalleDeUnSiloIncluyeSuGranjaYDiasRestantes() = runBlocking {
        val silo = repositorio.silo("A-01").first()!!
        assertEquals("Granja Los Aromos", silo.granjaNombre)
        assertEquals(EstadoSilo.CRITICO, silo.estado)
        assertNull(repositorio.silo("X-99").first())
    }

    @Test
    fun restablecerVuelveALosDatosIniciales() = runBlocking {
        repositorio.registrarMovimiento("P-04", TipoMovimiento.CARGA, 10_000.0, "", "Juan").getOrThrow()
        repositorio.restablecerDatos()
        assertEquals(12, repositorio.silos.first().size)
        assertEquals(25_000.0 * 0.15, nivel("P-04"), 1.0)
    }
}
