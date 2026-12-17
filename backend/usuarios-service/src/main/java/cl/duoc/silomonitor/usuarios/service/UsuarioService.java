package cl.duoc.silomonitor.usuarios.service;

import cl.duoc.silomonitor.usuarios.dto.LoginRequest;
import cl.duoc.silomonitor.usuarios.dto.RegistroRequest;
import cl.duoc.silomonitor.usuarios.dto.UsuarioDto;
import cl.duoc.silomonitor.usuarios.exception.CredencialesInvalidasException;
import cl.duoc.silomonitor.usuarios.exception.UsuarioExistenteException;
import cl.duoc.silomonitor.usuarios.exception.UsuarioNoEncontradoException;
import cl.duoc.silomonitor.usuarios.model.Rol;
import cl.duoc.silomonitor.usuarios.model.Usuario;
import cl.duoc.silomonitor.usuarios.repository.UsuarioRepository;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lógica de usuarios: registro, inicio de sesión y administración de roles. */
@Service
public class UsuarioService {

    private final UsuarioRepository repositorio;
    private final PasswordEncoder cifrador;
    private final Clock reloj;

    public UsuarioService(UsuarioRepository repositorio, PasswordEncoder cifrador, Clock reloj) {
        this.repositorio = repositorio;
        this.cifrador = cifrador;
        this.reloj = reloj;
    }

    /** El correo se guarda siempre en minúsculas y sin espacios, así el login no distingue mayúsculas. */
    static String normalizarCorreo(String correo) {
        return correo.trim().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public UsuarioDto registrar(RegistroRequest request) {
        String correo = normalizarCorreo(request.correo());
        if (repositorio.existsById(correo)) {
            throw new UsuarioExistenteException();
        }
        String nombre = request.nombre().trim().replaceAll("\\s+", " ");
        Usuario usuario = new Usuario(correo, nombre, request.rol(), cifrador.encode(request.clave()), reloj.millis());
        return UsuarioDto.desde(repositorio.save(usuario));
    }

    @Transactional(readOnly = true)
    public UsuarioDto login(LoginRequest request) {
        Usuario usuario = repositorio.findById(normalizarCorreo(request.correo()))
                .filter(u -> cifrador.matches(request.clave(), u.getClaveHash()))
                .orElseThrow(CredencialesInvalidasException::new);
        return UsuarioDto.desde(usuario);
    }

    @Transactional(readOnly = true)
    public List<UsuarioDto> listar(Rol rol) {
        List<Usuario> usuarios = (rol == null)
                ? repositorio.findAllByOrderByNombreAsc()
                : repositorio.findByRolOrderByNombreAsc(rol);
        return usuarios.stream().map(UsuarioDto::desde).toList();
    }

    @Transactional(readOnly = true)
    public UsuarioDto obtener(String correo) {
        return UsuarioDto.desde(buscar(correo));
    }

    @Transactional
    public UsuarioDto cambiarRol(String correo, Rol rol) {
        Usuario usuario = buscar(correo);
        usuario.setRol(rol);
        return UsuarioDto.desde(repositorio.save(usuario));
    }

    @Transactional
    public void eliminar(String correo) {
        repositorio.delete(buscar(correo));
    }

    private Usuario buscar(String correo) {
        String normalizado = normalizarCorreo(correo);
        return repositorio.findById(normalizado).orElseThrow(() -> new UsuarioNoEncontradoException(normalizado));
    }
}
