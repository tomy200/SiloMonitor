package cl.duoc.silomonitor.usuarios.dto;

import cl.duoc.silomonitor.usuarios.model.Rol;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Cuerpo de POST /api/usuarios/registro. Las reglas son las mismas que valida la app. */
public record RegistroRequest(
        @NotBlank(message = "Ingresa tu nombre completo")
        @Size(min = 3, max = 50, message = "El nombre debe tener entre 3 y 50 caracteres")
        @Pattern(regexp = "^[A-Za-zÁÉÍÓÚÜÑáéíóúüñ' ]+ [A-Za-zÁÉÍÓÚÜÑáéíóúüñ' ]+$", message = "Ingresa nombre y apellido, solo con letras")
        String nombre,

        @NotBlank(message = "Ingresa tu correo electrónico")
        @Email(message = "Formato de correo inválido")
        String correo,

        @NotBlank(message = "Crea una contraseña")
        @Size(min = 8, message = "La contraseña debe tener al menos 8 caracteres")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "La contraseña debe incluir letras y números")
        String clave,

        @NotNull(message = "Selecciona en qué te desempeñarás")
        Rol rol
) {
}
