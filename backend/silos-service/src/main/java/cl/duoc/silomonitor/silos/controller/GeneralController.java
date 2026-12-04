package cl.duoc.silomonitor.silos.controller;

import cl.duoc.silomonitor.silos.config.CargaDatosIniciales;
import cl.duoc.silomonitor.silos.dto.EstadoServicioDto;
import cl.duoc.silomonitor.silos.dto.GranjaDto;
import cl.duoc.silomonitor.silos.repository.SiloRepository;
import cl.duoc.silomonitor.silos.service.SiloService;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Estado del servicio, granjas y simulación para la demostración. */
@RestController
@RequestMapping("/api")
public class GeneralController {

    private final SiloService siloService;
    private final SiloRepository siloRepository;
    private final CargaDatosIniciales cargaDatosIniciales;
    private final Clock reloj;

    public GeneralController(SiloService siloService, SiloRepository siloRepository,
                             CargaDatosIniciales cargaDatosIniciales, Clock reloj) {
        this.siloService = siloService;
        this.siloRepository = siloRepository;
        this.cargaDatosIniciales = cargaDatosIniciales;
        this.reloj = reloj;
    }

    /** GET /api/estado : la app lo usa en "Probar conexión". */
    @GetMapping("/estado")
    public EstadoServicioDto estado() {
        return new EstadoServicioDto("silos-service", "1.0.0", "OK", reloj.millis(), siloRepository.count());
    }

    /** GET /api/granjas */
    @GetMapping("/granjas")
    public List<GranjaDto> granjas() {
        return siloService.listarGranjas();
    }

    /** POST /api/simulacion/reiniciar : vuelve a los 12 silos de demostración. */
    @PostMapping("/simulacion/reiniciar")
    public Map<String, Object> reiniciar() {
        cargaDatosIniciales.reiniciar();
        return Map.of("reiniciado", true, "silos", siloRepository.count());
    }

    /** POST /api/simulacion/avanzar?horas=24 : adelanta el consumo para mostrar alertas en la demo. */
    @PostMapping("/simulacion/avanzar")
    public Map<String, Object> avanzar(@RequestParam(defaultValue = "24") double horas) {
        int alertas = siloService.simularConsumo(horas);
        return Map.of("horasSimuladas", horas, "alertasNuevas", alertas);
    }
}
