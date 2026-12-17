package cl.duoc.silomonitor.usuarios.config;

import cl.duoc.silomonitor.usuarios.model.Rol;
import cl.duoc.silomonitor.usuarios.model.Usuario;
import cl.duoc.silomonitor.usuarios.repository.UsuarioRepository;
import java.time.Clock;
import java.util.List;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** La primera vez carga los 3 usuarios de prueba de la app (uno por rol). */
@Component
public class CargaUsuariosDemo implements CommandLineRunner {

    private final UsuarioRepository repositorio;
    private final PasswordEncoder cifrador;
    private final Clock reloj;

    public CargaUsuariosDemo(UsuarioRepository repositorio, PasswordEncoder cifrador, Clock reloj) {
        this.repositorio = repositorio;
        this.cifrador = cifrador;
        this.reloj = reloj;
    }

    @Override
    public void run(String... args) {
        if (repositorio.count() > 0) return;
        long ahora = reloj.millis();
        repositorio.saveAll(List.of(
                new Usuario("operario@silomonitor.test", "Juan Pérez", Rol.OPERARIO, cifrador.encode("Operario123"), ahora),
                new Usuario("supervisor@silomonitor.test", "Carla Muñoz", Rol.SUPERVISOR, cifrador.encode("Super1234"), ahora),
                new Usuario("jefatura@silomonitor.test", "Roberto Díaz", Rol.JEFATURA, cifrador.encode("Jefatura123"), ahora)
        ));
    }
}
