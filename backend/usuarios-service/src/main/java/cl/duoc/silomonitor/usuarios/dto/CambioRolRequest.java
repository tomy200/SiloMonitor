package cl.duoc.silomonitor.usuarios.dto;

import cl.duoc.silomonitor.usuarios.model.Rol;
import jakarta.validation.constraints.NotNull;

/** Cuerpo de PUT /api/usuarios/{correo}/rol. */
public record CambioRolRequest(@NotNull(message = "Indica el nuevo rol") Rol rol) {
}
