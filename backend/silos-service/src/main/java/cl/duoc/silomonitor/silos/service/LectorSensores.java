package cl.duoc.silomonitor.silos.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Simula los sensores de nivel: cada minuto descuenta el consumo de los silos.
 * Para que la demo se note, 1 minuto real equivale a {@code horasPorMinuto} horas de consumo (por defecto 0,5).
 * Se desactiva con silos.simulacion.activa=false (por ejemplo, en las pruebas).
 */
@Component
@EnableScheduling
@ConditionalOnProperty(name = "silos.simulacion.activa", havingValue = "true", matchIfMissing = true)
public class LectorSensores {

    private static final Logger log = LoggerFactory.getLogger(LectorSensores.class);

    private final SiloService siloService;
    private final double horasPorMinuto;

    public LectorSensores(SiloService siloService,
                          @Value("${silos.simulacion.horas-por-minuto:0.5}") double horasPorMinuto) {
        this.siloService = siloService;
        this.horasPorMinuto = horasPorMinuto;
    }

    @Scheduled(initialDelay = 60_000, fixedRate = 60_000)
    public void leer() {
        int alertas = siloService.simularConsumo(horasPorMinuto);
        log.info("Lectura de sensores: {} h de consumo simuladas, {} alertas nuevas", horasPorMinuto, alertas);
    }
}
