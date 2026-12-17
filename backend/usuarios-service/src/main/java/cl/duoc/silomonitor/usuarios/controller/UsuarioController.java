package cl.duoc.silomonitor.usuarios.controller;

import cl.duoc.silomonitor.usuarios.dto.CambioRolRequest;
import cl.duoc.silomonitor.usuarios.dto.LoginRequest;
import cl.duoc.silomonitor.usuarios.dto.RegistroRequest;
import cl.duoc.silomonitor.usuarios.dto.UsuarioDto;
import cl.duoc.silomonitor.usuarios.model.Rol;
import cl.duoc.silomonitor.usuarios.service.UsuarioService;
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

/** Endpoints del microservicio de usuarios. */
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioService servicio;

    public UsuarioController(UsuarioService servicio) {
        this.servicio = servicio;
    }

    /** POST /api/usuarios/registro : crea una cuenta (201) o responde 409 si el correo ya existe. */
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDto registrar(@Valid @RequestBody RegistroRequest request) {
        return servicio.registrar(request);
    }

    /** POST /api/usuarios/login : 200 con el usuario, o 401 si las credenciales no coinciden. */
    @PostMapping("/login")
    public UsuarioDto login(@Valid @RequestBody LoginRequest request) {
        return servicio.login(request);
    }

    /** GET /api/usuarios o /api/usuarios?rol=SUPERVISOR */
    @GetMapping
    public List<UsuarioDto> listar(@RequestParam(required = false) Rol rol) {
        return servicio.listar(rol);
    }

    /** GET /api/usuarios/{correo} */
    @GetMapping("/{correo}")
    public UsuarioDto obtener(@PathVariable String correo) {
        return servicio.obtener(correo);
    }

    /** PUT /api/usuarios/{correo}/rol : cambia el cargo del usuario. */
    @PutMapping("/{correo}/rol")
    public UsuarioDto cambiarRol(@PathVariable String correo, @Valid @RequestBody CambioRolRequest request) {
        return servicio.cambiarRol(correo, request.rol());
    }

    /** DELETE /api/usuarios/{correo} */
    @DeleteMapping("/{correo}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable String correo) {
        servicio.eliminar(correo);
    }
}
