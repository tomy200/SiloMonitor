package cl.duoc.silomonitor.silos.dto;

/** Respuesta del POST de movimiento: el movimiento guardado, el silo actualizado y si se generó alerta. */
public record MovimientoResponse(
        MovimientoDto movimiento,
        SiloDto silo,
        boolean alertaGenerada
) {
}
