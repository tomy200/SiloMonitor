package cl.duoc.silomonitor.usuarios.controller;

import cl.duoc.silomonitor.usuarios.repository.UsuarioRepository;
import java.time.Clock;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** GET /api/estado : la app lo usa en "Probar conexión". */
@RestController
public class EstadoController {

    private final UsuarioRepository repositorio;
    private final Clock reloj;

    public EstadoController(UsuarioRepository repositorio, Clock reloj) {
        this.repositorio = repositorio;
        this.reloj = reloj;
    }

    @GetMapping("/api/estado")
    public Map<String, Object> estado() {
        return Map.of("servicio", "usuarios-service", "version", "1.0.0", "estado", "OK",
                "hora", reloj.millis(), "usuarios", repositorio.count());
    }
}
