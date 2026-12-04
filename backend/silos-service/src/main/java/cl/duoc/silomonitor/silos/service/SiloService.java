package cl.duoc.silomonitor.silos.service;

import cl.duoc.silomonitor.silos.dto.AlertaDto;
import cl.duoc.silomonitor.silos.dto.GranjaDto;
import cl.duoc.silomonitor.silos.dto.MovimientoDto;
import cl.duoc.silomonitor.silos.dto.MovimientoRequest;
import cl.duoc.silomonitor.silos.dto.MovimientoResponse;
import cl.duoc.silomonitor.silos.dto.SiloCreateRequest;
import cl.duoc.silomonitor.silos.dto.SiloDto;
import cl.duoc.silomonitor.silos.dto.SiloUpdateRequest;
import cl.duoc.silomonitor.silos.exception.ConflictoException;
import cl.duoc.silomonitor.silos.exception.RecursoNoEncontradoException;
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
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lógica de negocio del microservicio: movimientos, reglas de capacidad y alertas.
 * Los controladores solo reciben la petición y llaman a este servicio.
 */
@Service
public class SiloService {

    public static final String USUARIO_SENSOR = "Sistema de monitoreo";

    private final GranjaRepository granjaRepository;
    private final SiloRepository siloRepository;
    private final MovimientoRepository movimientoRepository;
    private final AlertaRepository alertaRepository;
    private final Clock reloj;

    public SiloService(GranjaRepository granjaRepository, SiloRepository siloRepository,
                       MovimientoRepository movimientoRepository, AlertaRepository alertaRepository,
                       Clock reloj) {
        this.granjaRepository = granjaRepository;
        this.siloRepository = siloRepository;
        this.movimientoRepository = movimientoRepository;
        this.alertaRepository = alertaRepository;
        this.reloj = reloj;
    }

    // ---------------------------- Consultas (GET) ----------------------------

    @Transactional(readOnly = true)
    public List<GranjaDto> listarGranjas() {
        return granjaRepository.findAll().stream().map(GranjaDto::desde).toList();
    }

    @Transactional(readOnly = true)
    public List<SiloDto> listarSilos(Integer granjaId) {
        List<Silo> silos = (granjaId == null)
                ? siloRepository.findAllByOrderByIdAsc()
                : siloRepository.findByGranjaIdOrderByIdAsc(granjaId);
        return silos.stream().map(SiloDto::desde).toList();
    }

    @Transactional(readOnly = true)
    public SiloDto obtenerSilo(String id) {
        return SiloDto.desde(buscarSilo(id));
    }

    @Transactional(readOnly = true)
    public List<MovimientoDto> listarMovimientos(String siloId) {
        buscarSilo(siloId); // 404 si el silo no existe
        return movimientoRepository.findBySiloIdOrderByFechaDesc(siloId).stream().map(MovimientoDto::desde).toList();
    }

    @Transactional(readOnly = true)
    public List<AlertaDto> listarAlertas(boolean soloActivas) {
        List<Alerta> alertas = soloActivas
                ? alertaRepository.findByAtendidaFalseOrderByFechaDesc()
                : alertaRepository.findAllByOrderByFechaDesc();
        return alertas.stream().map(AlertaDto::desde).toList();
    }

    // ---------------------------- Movimientos (POST) ----------------------------

    /** Registra una carga, descarga o consumo respetando la capacidad y el stock del silo. */
    @Transactional
    public MovimientoResponse registrarMovimiento(String siloId, MovimientoRequest request) {
        Silo silo = buscarSilo(siloId);
        double cantidad = request.cantidadKg();
        String observacion = request.observacion() == null ? "" : request.observacion().trim();

        if (request.tipo() == TipoMovimiento.CARGA) {
            double libre = silo.getCapacidadKg() - silo.getNivelKg();
            if (cantidad > libre) {
                throw new ReglaNegocioException(String.format(
                        "La carga supera la capacidad libre del silo (máx. %.0f kg)", Math.max(libre, 0)));
            }
        } else if (cantidad > silo.getNivelKg()) {
            throw new ReglaNegocioException(String.format(
                    "La cantidad supera el alimento disponible (máx. %.0f kg)", silo.getNivelKg()));
        }
        if (request.tipo() == TipoMovimiento.DESCARGA && observacion.isBlank()) {
            throw new ReglaNegocioException("Toda descarga debe indicar su motivo en la observación");
        }

        double nuevoNivel = nivelResultante(silo.getNivelKg(), request.tipo(), cantidad);
        long ahora = reloj.millis();
        Movimiento movimiento = movimientoRepository.save(new Movimiento(
                siloId, request.tipo(), cantidad, nuevoNivel, ahora, observacion, request.usuario().trim()));
        boolean alerta = actualizarNivel(silo, nuevoNivel, ahora, request.usuario().trim());
        return new MovimientoResponse(MovimientoDto.desde(movimiento), SiloDto.desde(silo), alerta);
    }

    // ---------------------------- CRUD de silos (POST / PUT / DELETE) ----------------------------

    @Transactional
    public SiloDto crearSilo(SiloCreateRequest request) {
        String id = request.id().trim();
        if (siloRepository.existsById(id)) {
            throw new ConflictoException("Ya existe un silo con el código " + id);
        }
        Granja granja = granjaRepository.findById(request.granjaId())
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la granja " + request.granjaId()));
        if (request.nivelKg() > request.capacidadKg()) {
            throw new ReglaNegocioException("El nivel inicial no puede superar la capacidad del silo");
        }
        Silo silo = siloRepository.save(new Silo(id, granja, request.nombre().trim(), request.tipoAlimento().trim(),
                request.capacidadKg(), request.nivelKg(), request.consumoDiarioKg(), reloj.millis()));
        if (silo.getEstado() != EstadoSilo.NORMAL) {
            alertaRepository.save(new Alerta(silo.getId(), silo.getEstado(), silo.getPorcentaje(),
                    mensajeAlerta(silo, silo.getEstado()), reloj.millis()));
        }
        return SiloDto.desde(silo);
    }

    @Transactional
    public SiloDto actualizarSilo(String id, SiloUpdateRequest request) {
        Silo silo = buscarSilo(id);
        if (request.capacidadKg() < silo.getNivelKg()) {
            throw new ReglaNegocioException(String.format(
                    "La capacidad no puede ser menor que el alimento que hay en el silo (%.0f kg)", silo.getNivelKg()));
        }
        silo.setNombre(request.nombre().trim());
        silo.setTipoAlimento(request.tipoAlimento().trim());
        silo.setCapacidadKg(request.capacidadKg());
        silo.setConsumoDiarioKg(request.consumoDiarioKg());
        silo.setUltimaActualizacion(reloj.millis());
        return SiloDto.desde(siloRepository.save(silo));
    }

    /** Elimina el silo junto con sus movimientos y alertas. */
    @Transactional
    public void eliminarSilo(String id) {
        Silo silo = buscarSilo(id);
        movimientoRepository.deleteBySiloId(silo.getId());
        alertaRepository.deleteBySiloId(silo.getId());
        siloRepository.delete(silo);
    }

    // ---------------------------- Alertas (PUT / DELETE) ----------------------------

    @Transactional
    public AlertaDto atenderAlerta(Long id, String usuario) {
        Alerta alerta = alertaRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe la alerta " + id));
        if (alerta.isAtendida()) {
            throw new ReglaNegocioException("La alerta ya fue atendida por " + alerta.getAtendidaPor());
        }
        alerta.atender(usuario.trim(), reloj.millis());
        return AlertaDto.desde(alertaRepository.save(alerta));
    }

    @Transactional
    public void eliminarAlerta(Long id) {
        if (!alertaRepository.existsById(id)) {
            throw new RecursoNoEncontradoException("No existe la alerta " + id);
        }
        alertaRepository.deleteById(id);
    }

    // ---------------------------- Simulación de sensores ----------------------------

    /**
     * Simula el paso del tiempo: cada silo consume su consumo diario proporcional a las horas.
     * Lo usa el lector automático (cada minuto) y el endpoint de demostración.
     * @return cuántas alertas nuevas se generaron
     */
    @Transactional
    public int simularConsumo(double horas) {
        if (horas <= 0 || horas > 168) {
            throw new ReglaNegocioException("Las horas a simular deben estar entre 1 y 168");
        }
        long ahora = reloj.millis();
        int alertas = 0;
        for (Silo silo : siloRepository.findAllByOrderByIdAsc()) {
            double consumo = Math.min(silo.getConsumoDiarioKg() * horas / 24.0, silo.getNivelKg());
            if (consumo <= 0) continue;
            double nuevoNivel = silo.getNivelKg() - consumo;
            movimientoRepository.save(new Movimiento(silo.getId(), TipoMovimiento.CONSUMO, consumo, nuevoNivel,
                    ahora, "Lectura automática del sensor", USUARIO_SENSOR));
            if (actualizarNivel(silo, nuevoNivel, ahora, USUARIO_SENSOR)) alertas++;
        }
        return alertas;
    }

    // ---------------------------- Reglas internas ----------------------------

    static double nivelResultante(double nivelActual, TipoMovimiento tipo, double cantidad) {
        return tipo == TipoMovimiento.CARGA ? nivelActual + cantidad : nivelActual - cantidad;
    }

    /**
     * Guarda el nuevo nivel y aplica la regla de alertas:
     * si el silo empeora se crea una alerta; si vuelve a Normal se cierran sus alertas activas.
     */
    private boolean actualizarNivel(Silo silo, double nuevoNivel, long ahora, String usuario) {
        EstadoSilo antes = silo.getEstado();
        silo.setNivelKg(nuevoNivel);
        silo.setUltimaActualizacion(ahora);
        siloRepository.save(silo);
        EstadoSilo despues = silo.getEstado();

        if (despues == EstadoSilo.NORMAL && antes != EstadoSilo.NORMAL) {
            alertaRepository.findBySiloIdAndAtendidaFalse(silo.getId())
                    .forEach(a -> a.atender("Reposición registrada por " + usuario, ahora));
        }
        if (despues.getGravedad() > antes.getGravedad()) {
            alertaRepository.save(new Alerta(silo.getId(), despues, silo.getPorcentaje(),
                    mensajeAlerta(silo, despues), ahora));
            return true;
        }
        return false;
    }

    public static String mensajeAlerta(Silo silo, EstadoSilo estado) {
        long pct = Math.round(silo.getPorcentaje());
        String granja = silo.getGranja().getNombre();
        return switch (estado) {
            case CRITICO -> silo.getNombre() + " (" + granja + ") está en nivel crítico: " + pct
                    + " % de capacidad. Requiere reposición inmediata.";
            case ADVERTENCIA -> silo.getNombre() + " (" + granja + ") bajó a " + pct
                    + " % de capacidad. Planifica su reposición.";
            case NORMAL -> silo.getNombre() + " (" + granja + ") volvió a nivel normal.";
        };
    }

    private Silo buscarSilo(String id) {
        return siloRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el silo " + id));
    }
}
