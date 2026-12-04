package cl.duoc.silomonitor.silos.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Cuerpo del POST para crear un silo nuevo. */
public record SiloCreateRequest(
        @NotBlank(message = "Indica el código del silo")
        @Pattern(regexp = "^[A-Z]-\\d{2}$", message = "El código debe tener el formato letra-dos dígitos, por ejemplo P-05")
        String id,

        @NotNull(message = "Indica la granja")
        Integer granjaId,

        @NotBlank(message = "Indica el nombre del silo")
        @Size(max = 40, message = "Máximo 40 caracteres")
        String nombre,

        @NotBlank(message = "Indica el tipo de alimento")
        @Size(max = 60, message = "Máximo 60 caracteres")
        String tipoAlimento,

        @NotNull(message = "Indica la capacidad en kilos")
        @Positive(message = "La capacidad debe ser mayor a 0")
        @DecimalMax(value = "200000", message = "La capacidad máxima es 200.000 kg")
        Double capacidadKg,

        @NotNull(message = "Indica el nivel inicial")
        @PositiveOrZero(message = "El nivel inicial no puede ser negativo")
        Double nivelKg,

        @NotNull(message = "Indica el consumo diario")
        @PositiveOrZero(message = "El consumo diario no puede ser negativo")
        Double consumoDiarioKg
) {
}
