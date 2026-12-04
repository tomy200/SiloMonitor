package cl.duoc.silomonitor.silos.dto;

import cl.duoc.silomonitor.silos.model.Alerta;
import cl.duoc.silomonitor.silos.model.EstadoSilo;

public record AlertaDto(
        Long id,
        String siloId,
        EstadoSilo nivel,
        double porcentaje,
        String mensaje,
        long fecha,
        boolean atendida,
        String atendidaPor,
        Long fechaAtencion
) {
    public static AlertaDto desde(Alerta a) {
        return new AlertaDto(a.getId(), a.getSiloId(), a.getNivel(), a.getPorcentaje(), a.getMensaje(),
                a.getFecha(), a.isAtendida(), a.getAtendidaPor(), a.getFechaAtencion());
    }
}
