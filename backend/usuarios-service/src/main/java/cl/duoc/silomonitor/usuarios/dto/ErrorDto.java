package cl.duoc.silomonitor.usuarios.dto;

import java.util.Map;

/** Mismo formato de error que silos-service, así la app los lee igual. */
public record ErrorDto(int status, String mensaje, Map<String, String> errores) {
}
