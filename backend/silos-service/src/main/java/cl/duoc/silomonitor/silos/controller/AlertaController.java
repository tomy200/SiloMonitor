package cl.duoc.silomonitor.silos.controller;

import cl.duoc.silomonitor.silos.dto.AlertaDto;
import cl.duoc.silomonitor.silos.dto.AtenderAlertaRequest;
import cl.duoc.silomonitor.silos.service.SiloService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Endpoints de alertas. */
@RestController
@RequestMapping("/api/alertas")
public class AlertaController {

    private final SiloService siloService;

    public AlertaController(SiloService siloService) {
        this.siloService = siloService;
    }

    /** GET /api/alertas o /api/alertas?activas=true */
    @GetMapping
    public List<AlertaDto> listar(@RequestParam(defaultValue = "false") boolean activas) {
        return siloService.listarAlertas(activas);
    }

    /** PUT /api/alertas/5/atender */
    @PutMapping("/{id}/atender")
    public AlertaDto atender(@PathVariable Long id, @Valid @RequestBody AtenderAlertaRequest request) {
        return siloService.atenderAlerta(id, request.usuario());
    }

    /** DELETE /api/alertas/5 */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        siloService.eliminarAlerta(id);
    }
}
