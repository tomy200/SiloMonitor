package cl.duoc.silomonitor.silos.controller;

import cl.duoc.silomonitor.silos.dto.MovimientoDto;
import cl.duoc.silomonitor.silos.dto.MovimientoRequest;
import cl.duoc.silomonitor.silos.dto.MovimientoResponse;
import cl.duoc.silomonitor.silos.dto.SiloCreateRequest;
import cl.duoc.silomonitor.silos.dto.SiloDto;
import cl.duoc.silomonitor.silos.dto.SiloUpdateRequest;
import cl.duoc.silomonitor.silos.service.SiloService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints de silos y sus movimientos. */
@RestController
@RequestMapping("/api/silos")
public class SiloController {

    private final SiloService siloService;

    public SiloController(SiloService siloService) {
        this.siloService = siloService;
    }

    /** GET /api/silos o /api/silos?granjaId=1 */
    @GetMapping
    public List<SiloDto> listar(@RequestParam(required = false) Integer granjaId) {
        return siloService.listarSilos(granjaId);
    }

    /** GET /api/silos/P-01 */
    @GetMapping("/{id}")
    public SiloDto obtener(@PathVariable String id) {
        return siloService.obtenerSilo(id);
    }

    /** POST /api/silos : crea un silo nuevo. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SiloDto crear(@Valid @RequestBody SiloCreateRequest request) {
        return siloService.crearSilo(request);
    }

    /** DELETE /api/silos/P-01 : elimina el silo con sus movimientos y alertas. */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable String id) {
        siloService.eliminarSilo(id);
    }

    /** PUT /api/silos/P-01 : edita nombre, tipo de alimento, capacidad y consumo diario. */
    @PutMapping("/{id}")
    public SiloDto actualizar(@PathVariable String id, @Valid @RequestBody SiloUpdateRequest request) {
        return siloService.actualizarSilo(id, request);
    }

    /** GET /api/silos/P-01/movimientos */
    @GetMapping("/{id}/movimientos")
    public List<MovimientoDto> movimientos(@PathVariable String id) {
        return siloService.listarMovimientos(id);
    }

    /** POST /api/silos/P-01/movimientos : registra una carga, descarga o consumo. */
    @PostMapping("/{id}/movimientos")
    @ResponseStatus(HttpStatus.CREATED)
    public MovimientoResponse registrarMovimiento(@PathVariable String id,
                                                  @Valid @RequestBody MovimientoRequest request) {
        return siloService.registrarMovimiento(id, request);
    }
}
