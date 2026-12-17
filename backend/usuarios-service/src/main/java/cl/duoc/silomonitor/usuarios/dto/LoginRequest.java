package cl.duoc.silomonitor.usuarios.dto;

import jakarta.validation.constraints.NotBlank;

/** Cuerpo de POST /api/usuarios/login. */
public record LoginRequest(
        @NotBlank(message = "Ingresa tu correo electrónico") String correo,
        @NotBlank(message = "Ingresa tu contraseña") String clave
) {
}
