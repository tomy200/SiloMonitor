package cl.duoc.silomonitor.silos.config;

import cl.duoc.silomonitor.silos.model.Alerta;
import cl.duoc.silomonitor.silos.model.EstadoSilo;
import cl.duoc.silomonitor.silos.model.Granja;
import cl.duoc.silomonitor.silos.model.Silo;
import cl.duoc.silomonitor.silos.repository.AlertaRepository;
import cl.duoc.silomonitor.silos.repository.GranjaRepository;
import cl.duoc.silomonitor.silos.repository.MovimientoRepository;
import cl.duoc.silomonitor.silos.repository.SiloRepository;
import cl.duoc.silomonitor.silos.service.SiloService;
import java.time.Clock;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Carga los mismos datos de demostración que trae la app (3 granjas y 12 silos),
 * para que los identificadores coincidan al sincronizar.
 */
@Component
public class CargaDatosIniciales implements CommandLineRunner {

    private final GranjaRepository granjaRepository;
    private final SiloRepository siloRepository;
    private final AlertaRepository alertaRepository;
    private final MovimientoRepository movimientoRepository;
    private final Clock reloj;

    public CargaDatosIniciales(GranjaRepository granjaRepository, SiloRepository siloRepository,
                               AlertaRepository alertaRepository, MovimientoRepository movimientoRepository,
                               Clock reloj) {
        this.granjaRepository = granjaRepository;
        this.siloRepository = siloRepository;
        this.alertaRepository = alertaRepository;
        this.movimientoRepository = movimientoRepository;
        this.reloj = reloj;
    }

    /** Borra todo y vuelve a cargar los datos de demostración (POST /api/simulacion/reiniciar). */
    @Transactional
    public void reiniciar() {
        alertaRepository.deleteAll();
        movimientoRepository.deleteAll();
        siloRepository.deleteAll();
        granjaRepository.deleteAll();
        siloRepository.flush();
        run();
    }

    private record SiloBase(String id, int granjaId, String tipoAlimento, double capacidadKg,
                            double porcentaje, double consumoDiarioPct) {
    }

    @Override
    public void run(String... args) {
        if (siloRepository.count() > 0) return;

        List<Granja> granjas = granjaRepository.saveAll(List.of(
                new Granja(1, "Granja El Peumo", "Melipilla"),
                new Granja(2, "Granja Santa Elena", "San Pedro"),
                new Granja(3, "Granja Los Aromos", "Alhué")
        ));

        List<SiloBase> bases = List.of(
                new SiloBase("P-01", 1, "Inicio pollo broiler", 18_000, 72, 0.055),
                new SiloBase("P-02", 1, "Crecimiento pollo broiler", 22_000, 26, 0.060),
                new SiloBase("P-03", 1, "Terminación pollo broiler", 25_000, 54, 0.050),
                new SiloBase("P-04", 1, "Terminación pollo broiler", 25_000, 15, 0.065),
                new SiloBase("E-01", 2, "Postura gallinas", 15_000, 88, 0.045),
                new SiloBase("E-02", 2, "Postura gallinas", 15_000, 41, 0.050),
                new SiloBase("E-03", 2, "Recría pollitas", 12_000, 23, 0.055),
                new SiloBase("E-04", 2, "Crecimiento pavo", 20_000, 63, 0.050),
                new SiloBase("A-01", 3, "Engorda pavo", 30_000, 11, 0.060),
                new SiloBase("A-02", 3, "Engorda pavo", 30_000, 47, 0.045),
                new SiloBase("A-03", 3, "Inicio pavo", 16_000, 35, 0.050),
                new SiloBase("A-04", 3, "Engorda cerdos", 28_000, 81, 0.040)
        );

        long ahora = reloj.millis();
        for (SiloBase b : bases) {
            Granja granja = granjas.stream().filter(g -> g.getId() == b.granjaId()).findFirst().orElseThrow();
            Silo silo = siloRepository.save(new Silo(b.id(), granja, "Silo " + b.id(), b.tipoAlimento(),
                    b.capacidadKg(), b.capacidadKg() * b.porcentaje() / 100.0,
                    b.capacidadKg() * b.consumoDiarioPct(), ahora));
            EstadoSilo estado = silo.getEstado();
            if (estado != EstadoSilo.NORMAL) {
                alertaRepository.save(new Alerta(silo.getId(), estado, silo.getPorcentaje(),
                        SiloService.mensajeAlerta(silo, estado), ahora));
            }
        }
    }
}
