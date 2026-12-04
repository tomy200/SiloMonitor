package cl.duoc.silomonitor.silos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.silomonitor.silos.dto.MovimientoRequest;
import cl.duoc.silomonitor.silos.dto.MovimientoResponse;
import cl.duoc.silomonitor.silos.exception.ReglaNegocioException;
import cl.duoc.silomonitor.silos.model.Alerta;
import cl.duoc.silomonitor.silos.model.EstadoSilo;
import cl.duoc.silomonitor.silos.model.Granja;
import cl.duoc.silomonitor.silos.model.Movimiento;
import cl.duoc.silomonitor.silos.model.Silo;
import cl.duoc.silomonitor.silos.model.TipoMovimiento;
import cl.duoc.silomonitor.silos.repository.AlertaRepository;
import cl.duoc.silomonitor.silos.repository.GranjaRepository;
import cl.duoc.silomonitor.silos.repository.MovimientoRepository;
import cl.duoc.silomonitor.silos.repository.SiloRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Pruebas unitarias de las reglas del servicio, con los repositorios simulados (Mockito). */
@ExtendWith(MockitoExtension.class)
class SiloServiceTest {

    @Mock private GranjaRepository granjaRepository;
    @Mock private SiloRepository siloRepository;
    @Mock private MovimientoRepository movimientoRepository;
    @Mock private AlertaRepository alertaRepository;

    private SiloService servicio;
    private Silo silo;

    @BeforeEach
    void preparar() {
        Clock reloj = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneId.of("UTC"));
        servicio = new SiloService(granjaRepository, siloRepository, movimientoRepository, alertaRepository, reloj);
        // Silo de 10.000 kg al 35 % (Normal)
        silo = new Silo("P-01", new Granja(1, "Granja El Peumo", "Melipilla"), "Silo P-01",
                "Inicio pollo broiler", 10_000, 3_500, 500, 0);
    }

    @Test
    @DisplayName("Un consumo que deja el silo bajo el 20 % genera una alerta crítica")
    void consumoGeneraAlertaCritica() {
        when(siloRepository.findById("P-01")).thenReturn(Optional.of(silo));
        when(movimientoRepository.save(any(Movimiento.class))).thenAnswer(i -> i.getArgument(0));

        MovimientoResponse respuesta = servicio.registrarMovimiento("P-01",
                new MovimientoRequest(TipoMovimiento.CONSUMO, 2_000.0, "", "Juan Pérez"));

        assertThat(respuesta.silo().nivelKg()).isEqualTo(1_500.0);
        assertThat(respuesta.silo().estado()).isEqualTo(EstadoSilo.CRITICO);
        assertThat(respuesta.alertaGenerada()).isTrue();
        verify(alertaRepository).save(any(Alerta.class));
    }

    @Test
    @DisplayName("No se puede consumir más alimento del que hay")
    void noPermiteConsumirDeMas() {
        when(siloRepository.findById("P-01")).thenReturn(Optional.of(silo));
        assertThatThrownBy(() -> servicio.registrarMovimiento("P-01",
                new MovimientoRequest(TipoMovimiento.CONSUMO, 4_000.0, "", "Juan Pérez")))
                .isInstanceOf(ReglaNegocioException.class)
                .hasMessageContaining("supera el alimento disponible");
        verify(movimientoRepository, never()).save(any());
    }

    @Test
    @DisplayName("El estado se calcula con los umbrales 30 % y 20 %")
    void umbrales() {
        assertThat(EstadoSilo.desdePorcentaje(30.1)).isEqualTo(EstadoSilo.NORMAL);
        assertThat(EstadoSilo.desdePorcentaje(30.0)).isEqualTo(EstadoSilo.ADVERTENCIA);
        assertThat(EstadoSilo.desdePorcentaje(20.0)).isEqualTo(EstadoSilo.ADVERTENCIA);
        assertThat(EstadoSilo.desdePorcentaje(19.9)).isEqualTo(EstadoSilo.CRITICO);
    }
}
