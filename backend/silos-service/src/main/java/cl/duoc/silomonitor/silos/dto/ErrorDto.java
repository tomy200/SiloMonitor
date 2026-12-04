package cl.duoc.silomonitor.silos.dto;

import java.util.Map;

/** Formato único de error: un mensaje general y, si corresponde, el error de cada campo. */
public record ErrorDto(int status, String mensaje, Map<String, String> errores) {
}
