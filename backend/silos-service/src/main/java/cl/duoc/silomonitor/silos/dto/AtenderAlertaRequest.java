package cl.duoc.silomonitor.silos.dto;

import jakarta.validation.constraints.NotBlank;

public record AtenderAlertaRequest(
        @NotBlank(message = "Indica quién atiende la alerta")
        String usuario
) {
}
