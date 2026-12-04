package cl.duoc.silomonitor.silos.dto;

import cl.duoc.silomonitor.silos.model.TipoMovimiento;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Cuerpo del POST para registrar un movimiento. Se valida antes de llegar al servicio. */
public record MovimientoRequest(
        @NotNull(message = "Indica el tipo de movimiento")
        TipoMovimiento tipo,

        @NotNull(message = "Indica la cantidad en kilos")
        @Positive(message = "La cantidad debe ser mayor a 0")
        Double cantidadKg,

        @Size(max = 200, message = "La observación admite máximo 200 caracteres")
        String observacion,

        @NotBlank(message = "Indica quién registra el movimiento")
        String usuario
) {
}
