package cl.duoc.silomonitor.silos.dto;

import cl.duoc.silomonitor.silos.model.Movimiento;
import cl.duoc.silomonitor.silos.model.TipoMovimiento;

public record MovimientoDto(
        Long id,
        String siloId,
        TipoMovimiento tipo,
        double cantidadKg,
        double nivelResultanteKg,
        long fecha,
        String observacion,
        String usuario
) {
    public static MovimientoDto desde(Movimiento m) {
        return new MovimientoDto(m.getId(), m.getSiloId(), m.getTipo(), m.getCantidadKg(),
                m.getNivelResultanteKg(), m.getFecha(), m.getObservacion(), m.getUsuario());
    }
}
