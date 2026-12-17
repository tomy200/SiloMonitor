package cl.duoc.silomonitor.usuarios.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class SeguridadConfig {

    /** BCrypt: cada contraseña se guarda con una sal distinta y es lento de forzar. */
    @Bean
    public PasswordEncoder cifrador() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public Clock reloj() {
        return Clock.systemDefaultZone();
    }
}
