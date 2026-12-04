package cl.duoc.silomonitor.silos.dto;

/** Respuesta de GET /api/estado: la app la usa para "Probar conexión". */
public record EstadoServicioDto(String servicio, String version, String estado, long hora, long silos) {
}
