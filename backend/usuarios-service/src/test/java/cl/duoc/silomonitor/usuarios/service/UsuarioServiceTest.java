package cl.duoc.silomonitor.usuarios.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.silomonitor.usuarios.dto.LoginRequest;
import cl.duoc.silomonitor.usuarios.dto.RegistroRequest;
import cl.duoc.silomonitor.usuarios.dto.UsuarioDto;
import cl.duoc.silomonitor.usuarios.exception.CredencialesInvalidasException;
import cl.duoc.silomonitor.usuarios.exception.UsuarioExistenteException;
import cl.duoc.silomonitor.usuarios.model.Rol;
import cl.duoc.silomonitor.usuarios.model.Usuario;
import cl.duoc.silomonitor.usuarios.repository.UsuarioRepository;
import java.time.Clock;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/** Reglas del servicio con el repositorio simulado (Mockito) y BCrypt real. */
@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository repositorio;

    private final BCryptPasswordEncoder cifrador = new BCryptPasswordEncoder();
    private UsuarioService servicio;

    @BeforeEach
    void preparar() {
        servicio = new UsuarioService(repositorio, cifrador, Clock.systemUTC());
    }

    @Test
    @DisplayName("Al registrar, la contraseña se guarda cifrada con BCrypt y el correo en minúsculas")
    void registraCifrando() {
        when(repositorio.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));

        UsuarioDto dto = servicio.registrar(new RegistroRequest("  Ana   Rojas ", "Ana@Granja.CL", "Clave1234", Rol.OPERARIO));

        ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);
        verify(repositorio).save(guardado.capture());
        assertThat(dto.correo()).isEqualTo("ana@granja.cl");
        assertThat(dto.nombre()).isEqualTo("Ana Rojas");
        assertThat(guardado.getValue().getClaveHash()).isNotEqualTo("Clave1234").startsWith("$2");
        assertThat(cifrador.matches("Clave1234", guardado.getValue().getClaveHash())).isTrue();
    }

    @Test
    @DisplayName("No registra un correo que ya existe")
    void noDuplica() {
        when(repositorio.existsById("ana@granja.cl")).thenReturn(true);
        assertThatThrownBy(() -> servicio.registrar(new RegistroRequest("Ana Rojas", "ana@granja.cl", "Clave1234", Rol.OPERARIO)))
                .isInstanceOf(UsuarioExistenteException.class);
        verify(repositorio, never()).save(any());
    }

    @Test
    @DisplayName("El login compara contra el hash y rechaza una clave incorrecta")
    void login() {
        Usuario ana = new Usuario("ana@granja.cl", "Ana Rojas", Rol.OPERARIO, cifrador.encode("Clave1234"), 0L);
        when(repositorio.findById("ana@granja.cl")).thenReturn(Optional.of(ana));

        assertThat(servicio.login(new LoginRequest("ANA@granja.cl", "Clave1234")).rol()).isEqualTo(Rol.OPERARIO);
        assertThatThrownBy(() -> servicio.login(new LoginRequest("ana@granja.cl", "Otra1234")))
                .isInstanceOf(CredencialesInvalidasException.class)
                .hasMessage("Correo o contraseña incorrectos");
    }
}
